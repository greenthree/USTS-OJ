package top.hcode.hoj.manager.oj;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.exception.StatusForbiddenException;
import top.hcode.hoj.config.ContestSignupConfig;
import top.hcode.hoj.dao.contest.ContestSignupEntityService;
import top.hcode.hoj.dao.user.UserInfoEntityService;
import top.hcode.hoj.pojo.dto.ContestSignupDTO;
import top.hcode.hoj.pojo.entity.contest.ContestSignup;
import top.hcode.hoj.pojo.entity.user.UserInfo;
import top.hcode.hoj.pojo.vo.ContestSignupStatusVO;
import top.hcode.hoj.pojo.vo.ContestSignupVO;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.validator.ContestSignupValidator;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ContestSignupManagerTest {

    private Subject subject;
    private AccountProfile profile;
    private ContestSignupEntityService signupEntityService;
    private UserInfoEntityService userInfoEntityService;
    private ContestSignupConfig signupConfig;
    private ContestSignupValidator validator;
    private ContestSignupManager manager;

    @BeforeEach
    void setUp() {
        subject = mock(Subject.class);
        profile = new AccountProfile();
        profile.setUid("uid-student-01");
        profile.setUsername("usts_alice");
        when(subject.getPrincipal()).thenReturn(profile);
        ThreadContext.bind(subject);

        signupEntityService = mock(ContestSignupEntityService.class);
        userInfoEntityService = mock(UserInfoEntityService.class);
        signupConfig = new ContestSignupConfig();
        signupConfig.setContestKey("usts-2027");
        signupConfig.setTitle("苏州科技大学程序设计校赛报名");
        signupConfig.setEnabled(true);
        signupConfig.setStartTime("");
        signupConfig.setEndTime("");
        signupConfig.setTimeZone("Asia/Shanghai");

        validator = new ContestSignupValidator();
        manager = new ContestSignupManager();
        ReflectionTestUtils.setField(manager, "contestSignupEntityService", signupEntityService);
        ReflectionTestUtils.setField(manager, "userInfoEntityService", userInfoEntityService);
        ReflectionTestUtils.setField(manager, "contestSignupConfig", signupConfig);
        ReflectionTestUtils.setField(manager, "contestSignupValidator", validator);
    }

    @AfterEach
    void tearDown() {
        ThreadContext.remove();
    }

    private ContestSignupDTO validDto() {
        return new ContestSignupDTO()
                .setQqNumber("123456789")
                .setRealname("张三")
                .setStudentId("2311401001")
                .setCollege("电子与信息工程学院")
                .setMajorClass("计算机2301")
                .setShowOnPublicRank(true);
    }

    @Test
    void validatorStrictlyEnforcesAll19UstsCollegesAndFieldFormats() throws Exception {
        assertEquals(19, ContestSignupValidator.ALLOWED_COLLEGE_LIST.size());
        for (String college : ContestSignupValidator.ALLOWED_COLLEGE_LIST) {
            ContestSignupDTO dto = validDto().setCollege("  " + college + "  ");
            assertDoesNotThrow(() -> validator.validateAndNormalize(dto));
            assertEquals(college, dto.getCollege());
        }

        // Unlisted / external colleges must be rejected
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setCollege("其他学院")));
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setCollege("校外")));
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setCollege("计算机科学与技术学院")));

        // QQ: 5-12 digits
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setQqNumber("1234")));
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setQqNumber("1234567890123")));
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setQqNumber("12345abc")));

        // Student ID: 6-20 digits
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setStudentId("12345")));
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setStudentId("123456789012345678901")));
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setStudentId("2311401A")));

        // Default showOnPublicRank -> true when omitted
        ContestSignupDTO defaultRankDto = validDto().setShowOnPublicRank(null);
        validator.validateAndNormalize(defaultRankDto);
        assertEquals(Boolean.TRUE, defaultRankDto.getShowOnPublicRank());

        // Control chars in realname or majorClass rejected
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setRealname("张三\n李四")));
        assertThrows(StatusFailException.class,
                () -> validator.validateAndNormalize(validDto().setMajorClass("计算机2301\r")));
    }

    @Test
    void configWindowEvaluationHandlesDisabledNotStartedOpenEndedAndInvalidRanges() {
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        Date now = ContestSignupConfig.parseTime("2027-04-15 12:00:00", zone, false);

        signupConfig.setEnabled(false);
        ContestSignupConfig.WindowEvaluation disabled = signupConfig.evaluate(now);
        assertFalse(disabled.isOpen());
        assertEquals(ContestSignupConfig.STATE_DISABLED, disabled.getState());
        assertFalse(signupConfig.isNavVisible());

        signupConfig.setEnabled(true);
        signupConfig.setStartTime("2027-04-16 00:00:00");
        signupConfig.setEndTime("2027-04-20 23:59:59");
        ContestSignupConfig.WindowEvaluation notStarted = signupConfig.evaluate(now);
        assertFalse(notStarted.isOpen());
        assertEquals(ContestSignupConfig.STATE_NOT_STARTED, notStarted.getState());
        assertTrue(signupConfig.isNavVisible());

        signupConfig.setStartTime("2027-04-10 00:00:00");
        signupConfig.setEndTime("2027-04-20 23:59:59");
        ContestSignupConfig.WindowEvaluation open = signupConfig.evaluate(now);
        assertTrue(open.isOpen());
        assertEquals(ContestSignupConfig.STATE_OPEN, open.getState());

        signupConfig.setStartTime("2027-04-01 00:00:00");
        signupConfig.setEndTime("2027-04-14 23:59:59");
        ContestSignupConfig.WindowEvaluation ended = signupConfig.evaluate(now);
        assertFalse(ended.isOpen());
        assertEquals(ContestSignupConfig.STATE_ENDED, ended.getState());

        // Inverted start > end fails closed
        signupConfig.setStartTime("2027-04-25 00:00:00");
        signupConfig.setEndTime("2027-04-20 00:00:00");
        ContestSignupConfig.WindowEvaluation inverted = signupConfig.evaluate(now);
        assertFalse(inverted.isOpen());
    }

    @Test
    void submitUpdateCancelBindsStrictlyToAuthenticatedSessionAndBlocksDuplicatesAndClosedWindow() throws Exception {
        when(signupEntityService.getOne(any(QueryWrapper.class), eq(false))).thenReturn(null);
        when(signupEntityService.save(any(ContestSignup.class))).thenReturn(true);

        ContestSignupVO created = manager.submitSignup(validDto());
        assertEquals("uid-student-01", created.getUid());
        assertEquals("usts_alice", created.getUsername());
        assertEquals("电子与信息工程学院", created.getCollege());

        ArgumentCaptor<ContestSignup> entityCaptor = ArgumentCaptor.forClass(ContestSignup.class);
        verify(signupEntityService).save(entityCaptor.capture());
        assertEquals("uid-student-01", entityCaptor.getValue().getUid());
        assertEquals("usts_alice", entityCaptor.getValue().getUsername());
        assertEquals("usts-2027", entityCaptor.getValue().getContestKey());

        // Duplicate check blocks second submission
        ContestSignup persisted = entityCaptor.getValue().setId(101L);
        when(signupEntityService.getOne(any(QueryWrapper.class), eq(false))).thenReturn(persisted);
        assertThrows(StatusFailException.class, () -> manager.submitSignup(validDto()));

        // Race condition DuplicateKeyException translated to StatusFailException
        when(signupEntityService.getOne(any(QueryWrapper.class), eq(false))).thenReturn(null);
        when(signupEntityService.save(any(ContestSignup.class))).thenThrow(new DuplicateKeyException("uk_contest_uid"));
        assertThrows(StatusFailException.class, () -> manager.submitSignup(validDto()));

        // Receipt query returns existing record
        when(signupEntityService.getOne(any(QueryWrapper.class), eq(false))).thenReturn(persisted);
        ContestSignupStatusVO status = manager.getMySignupStatus();
        assertTrue(status.getSignedUp());
        assertEquals("usts_alice", status.getSignup().getUsername());

        // Update existing record
        when(signupEntityService.update(any(UpdateWrapper.class))).thenReturn(true);
        ContestSignup updatedEntity = new ContestSignup()
                .setId(101L)
                .setContestKey("usts-2027")
                .setUid("uid-student-01")
                .setUsername("usts_alice")
                .setQqNumber("987654321")
                .setRealname("张三")
                .setStudentId("2311401001")
                .setCollege("数学科学学院")
                .setMajorClass("信计2302")
                .setShowOnPublicRank(false);
        when(signupEntityService.getOne(any(QueryWrapper.class), eq(false)))
                .thenReturn(persisted)
                .thenReturn(updatedEntity);
        ContestSignupVO updatedVo = manager.updateSignup(validDto()
                .setQqNumber("987654321")
                .setCollege("数学科学学院")
                .setMajorClass("信计2302")
                .setShowOnPublicRank(false));
        assertEquals("数学科学学院", updatedVo.getCollege());
        assertEquals(Boolean.FALSE, updatedVo.getShowOnPublicRank());

        // Cancel existing record
        when(signupEntityService.remove(any(QueryWrapper.class))).thenReturn(true);
        assertDoesNotThrow(() -> manager.cancelSignup());

        // When disabled or expired, submit / update / cancel are all intercepted
        signupConfig.setEnabled(false);
        assertThrows(StatusFailException.class, () -> manager.submitSignup(validDto()));
        assertThrows(StatusFailException.class, () -> manager.updateSignup(validDto()));
        assertThrows(StatusFailException.class, () -> manager.cancelSignup());

        // When unauthenticated, access is rejected
        signupConfig.setEnabled(true);
        when(subject.getPrincipal()).thenReturn(null);
        assertThrows(StatusForbiddenException.class, () -> manager.getMySignupStatus());
        assertThrows(StatusForbiddenException.class, () -> manager.submitSignup(validDto()));
    }

    @Test
    void exportCsvOutputsUtf8BomExactColumnsEmailJoinAndFormulaSanitization() throws Exception {
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        Date createTime = ContestSignupConfig.parseTime("2027-04-12 09:30:15", zone, false);

        ContestSignup row1 = new ContestSignup()
                .setId(1L)
                .setContestKey("usts-2027")
                .setUid("u-1")
                .setUsername("usts_alice")
                .setQqNumber("12345678")
                .setRealname("张三")
                .setStudentId("2311401001")
                .setCollege("电子与信息工程学院")
                .setMajorClass("计算机2301")
                .setShowOnPublicRank(true)
                .setGmtCreate(createTime);

        ContestSignup row2 = new ContestSignup()
                .setId(2L)
                .setContestKey("usts-2027")
                .setUid("u-2")
                .setUsername("usts_bob")
                .setQqNumber("87654321")
                .setRealname("=cmd,危险")
                .setStudentId("2311401002")
                .setCollege("数学科学学院")
                .setMajorClass("数学\"拔尖\"2301")
                .setShowOnPublicRank(false)
                .setGmtCreate(createTime);

        when(signupEntityService.list(any(QueryWrapper.class))).thenReturn(Arrays.asList(row1, row2));
        UserInfo u1 = new UserInfo().setUuid("u-1").setUsername("usts_alice").setEmail("alice@usts.edu.cn");
        UserInfo u2 = new UserInfo().setUuid("u-2").setUsername("usts_bob").setEmail("bob@usts.edu.cn");
        when(userInfoEntityService.list(any(QueryWrapper.class))).thenReturn(Arrays.asList(u1, u2));

        MockHttpServletResponse response = new MockHttpServletResponse();
        manager.exportSignupCsv(null, response);

        assertEquals("text/csv;charset=UTF-8", response.getContentType());
        assertTrue(response.getHeader("Content-disposition").contains("attachment;filename=contest_signup_usts-2027.csv"));

        byte[] rawBytes = response.getContentAsByteArray();
        assertTrue(rawBytes.length > 3);
        assertEquals((byte) 0xEF, rawBytes[0]);
        assertEquals((byte) 0xBB, rawBytes[1]);
        assertEquals((byte) 0xBF, rawBytes[2]);

        String csv = new String(Arrays.copyOfRange(rawBytes, 3, rawBytes.length), StandardCharsets.UTF_8);
        String[] lines = csv.split("\r\n");
        assertEquals(3, lines.length);
        assertEquals("uid,username,email,qq_number,realname,student_id,college,major_class,show_on_public_rank,gmt_create", lines[0]);
        assertEquals("u-1,usts_alice,alice@usts.edu.cn,12345678,张三,2311401001,电子与信息工程学院,计算机2301,1,2027-04-12 09:30:15", lines[1]);
        assertEquals("u-2,usts_bob,bob@usts.edu.cn,87654321,\"'=cmd,危险\",2311401002,数学科学学院,\"数学\"\"拔尖\"\"2301\",0,2027-04-12 09:30:15", lines[2]);

        // Also verify paginated admin list attaches email
        Page<ContestSignup> mockPage = new Page<>(1, 20, 2);
        mockPage.setRecords(Collections.singletonList(row1));
        when(signupEntityService.page(any(Page.class), any(QueryWrapper.class))).thenReturn(mockPage);
        assertEquals("alice@usts.edu.cn",
                manager.getAdminSignupPage(1, 20, null, null, null).getRecords().get(0).getEmail());
    }

    @Test
    void controllerBeanValidationAndAntiSpoofingViaMockMvc() throws Exception {
        top.hcode.hoj.service.oj.impl.ContestSignupServiceImpl service =
                new top.hcode.hoj.service.oj.impl.ContestSignupServiceImpl();
        ReflectionTestUtils.setField(service, "contestSignupManager", manager);

        top.hcode.hoj.controller.oj.ContestSignupController controller =
                new top.hcode.hoj.controller.oj.ContestSignupController();
        ReflectionTestUtils.setField(controller, "contestSignupService", service);

        org.springframework.test.web.servlet.MockMvc mockMvc =
                org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(controller)
                        .setControllerAdvice(new top.hcode.hoj.advice.GlobalExceptionAdvice())
                        .build();

        // 1. Invalid QQ triggers @Validated HTTP 400
        String invalidPayload = "{\"qqNumber\":\"123\",\"realname\":\"张三\",\"studentId\":\"2311401001\","
                + "\"college\":\"电子与信息工程学院\",\"majorClass\":\"计算机2301\",\"showOnPublicRank\":true}";
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/contest-signup")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.status").value(400));

        // 2. Spoofed uid/username in request body are ignored; authenticated Shiro profile is always used
        when(signupEntityService.getOne(any(QueryWrapper.class), eq(false))).thenReturn(null);
        when(signupEntityService.save(any(ContestSignup.class))).thenReturn(true);

        String spoofAttemptPayload = "{\"uid\":\"1\",\"username\":\"root\",\"qqNumber\":\"123456789\","
                + "\"realname\":\"张三\",\"studentId\":\"2311401001\",\"college\":\"电子与信息工程学院\","
                + "\"majorClass\":\"计算机2301\",\"showOnPublicRank\":true}";
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/contest-signup")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(spoofAttemptPayload))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.status").value(200))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.uid").value("uid-student-01"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.username").value("usts_alice"));
    }
}
