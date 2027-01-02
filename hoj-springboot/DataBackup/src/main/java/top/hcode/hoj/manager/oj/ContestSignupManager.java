package top.hcode.hoj.manager.oj;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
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
import top.hcode.hoj.utils.ShiroUtils;
import top.hcode.hoj.validator.ContestSignupValidator;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 校赛报名核心业务处理 Manager
 */
@Component
@Slf4j(topic = "hoj")
public class ContestSignupManager {

    public static final String CSV_HEADER =
            "uid,username,email,qq_number,realname,student_id,college,major_class,show_on_public_rank,gmt_create";

    private static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final int USER_BATCH_SIZE = 500;

    @Autowired
    private ContestSignupEntityService contestSignupEntityService;

    @Autowired
    private UserInfoEntityService userInfoEntityService;

    @Autowired
    private ContestSignupConfig contestSignupConfig;

    @Autowired
    private ContestSignupValidator contestSignupValidator;

    public ContestSignupStatusVO getPublicConfig() {
        return buildBaseStatusVO(contestSignupConfig.evaluate());
    }

    public ContestSignupStatusVO getMySignupStatus() throws StatusForbiddenException {
        AccountProfile profile = requireCurrentProfile();
        ContestSignupConfig.WindowEvaluation evaluation = contestSignupConfig.evaluate();
        ContestSignupStatusVO statusVO = buildBaseStatusVO(evaluation);
        statusVO.setUsername(profile.getUsername());

        String contestKey = StrUtil.trim(contestSignupConfig.getContestKey());
        if (StrUtil.isBlank(contestKey)) {
            statusVO.setSignedUp(false);
            return statusVO;
        }

        ContestSignup existing = findByContestAndUid(contestKey, profile.getUid());
        if (existing != null) {
            ContestSignupVO vo = toVO(existing, null);
            vo.setUsername(profile.getUsername());
            statusVO.setSignedUp(true).setSignup(vo);
        } else {
            statusVO.setSignedUp(false);
        }
        return statusVO;
    }

    public ContestSignupVO submitSignup(ContestSignupDTO dto) throws StatusFailException, StatusForbiddenException {
        AccountProfile profile = requireCurrentProfile();
        String contestKey = requireSignupOpen();
        contestSignupValidator.validateAndNormalize(dto);

        ContestSignup existing = findByContestAndUid(contestKey, profile.getUid());
        if (existing != null) {
            throw new StatusFailException("您已提交过本次校赛报名，请勿重复提交；如需调整请点击修改报名信息");
        }

        Date now = new Date();
        ContestSignup entity = new ContestSignup()
                .setContestKey(contestKey)
                .setUid(profile.getUid())
                .setUsername(profile.getUsername())
                .setQqNumber(dto.getQqNumber())
                .setRealname(dto.getRealname())
                .setStudentId(dto.getStudentId())
                .setCollege(dto.getCollege())
                .setMajorClass(dto.getMajorClass())
                .setShowOnPublicRank(dto.getShowOnPublicRank())
                .setGmtCreate(now)
                .setGmtModified(now);

        try {
            boolean saved = contestSignupEntityService.save(entity);
            if (!saved) {
                throw new StatusFailException("提交报名失败，请稍后重试");
            }
        } catch (DuplicateKeyException e) {
            throw new StatusFailException("您已提交过本次校赛报名，请勿重复提交");
        }

        ContestSignup persisted = findByContestAndUid(contestKey, profile.getUid());
        return toVO(persisted != null ? persisted : entity, null);
    }

    public ContestSignupVO updateSignup(ContestSignupDTO dto) throws StatusFailException, StatusForbiddenException {
        AccountProfile profile = requireCurrentProfile();
        String contestKey = requireSignupOpen();
        contestSignupValidator.validateAndNormalize(dto);

        ContestSignup existing = findByContestAndUid(contestKey, profile.getUid());
        if (existing == null) {
            throw new StatusFailException("未找到您的报名记录，请先提交报名");
        }

        Date now = new Date();
        UpdateWrapper<ContestSignup> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", existing.getId())
                .eq("contest_key", contestKey)
                .eq("uid", profile.getUid())
                .set("username", profile.getUsername())
                .set("qq_number", dto.getQqNumber())
                .set("realname", dto.getRealname())
                .set("student_id", dto.getStudentId())
                .set("college", dto.getCollege())
                .set("major_class", dto.getMajorClass())
                .set("show_on_public_rank", dto.getShowOnPublicRank())
                .set("gmt_modified", now);

        boolean updated = contestSignupEntityService.update(updateWrapper);
        if (!updated) {
            throw new StatusFailException("保存修改失败，请刷新页面后重试");
        }

        ContestSignup refreshed = findByContestAndUid(contestKey, profile.getUid());
        if (refreshed != null) {
            return toVO(refreshed, null);
        }
        existing.setUsername(profile.getUsername())
                .setQqNumber(dto.getQqNumber())
                .setRealname(dto.getRealname())
                .setStudentId(dto.getStudentId())
                .setCollege(dto.getCollege())
                .setMajorClass(dto.getMajorClass())
                .setShowOnPublicRank(dto.getShowOnPublicRank())
                .setGmtModified(now);
        return toVO(existing, null);
    }

    public void cancelSignup() throws StatusFailException, StatusForbiddenException {
        AccountProfile profile = requireCurrentProfile();
        String contestKey = requireSignupOpen();

        QueryWrapper<ContestSignup> wrapper = new QueryWrapper<>();
        wrapper.eq("contest_key", contestKey)
                .eq("uid", profile.getUid());
        boolean removed = contestSignupEntityService.remove(wrapper);
        if (!removed) {
            throw new StatusFailException("未找到您的报名记录或已撤销");
        }
    }

    public IPage<ContestSignupVO> getAdminSignupPage(Integer currentPage,
                                                     Integer limit,
                                                     String keyword,
                                                     String college,
                                                     String contestKey) throws StatusFailException {
        String targetContestKey = resolveTargetContestKey(contestKey);
        int pageNum = (currentPage == null || currentPage < 1) ? 1 : currentPage;
        int pageSize = (limit == null || limit < 1) ? 20 : Math.min(limit, 200);

        QueryWrapper<ContestSignup> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("contest_key", targetContestKey);
        if (StrUtil.isNotBlank(college)) {
            queryWrapper.eq("college", college.trim());
        }
        if (StrUtil.isNotBlank(keyword)) {
            String kw = keyword.trim();
            queryWrapper.and(w -> w.like("username", kw)
                    .or().like("realname", kw)
                    .or().like("student_id", kw)
                    .or().like("qq_number", kw)
                    .or().like("major_class", kw));
        }
        queryWrapper.orderByDesc("gmt_create").orderByDesc("id");

        IPage<ContestSignup> rawPage = contestSignupEntityService.page(new Page<>(pageNum, pageSize), queryWrapper);
        List<ContestSignup> records = rawPage.getRecords();
        Map<String, UserInfo> userMap = loadUserInfoMap(records);

        Page<ContestSignupVO> voPage = new Page<>(rawPage.getCurrent(), rawPage.getSize(), rawPage.getTotal());
        if (!CollectionUtils.isEmpty(records)) {
            List<ContestSignupVO> voList = records.stream()
                    .map(item -> toVO(item, userMap.get(item.getUid())))
                    .collect(Collectors.toList());
            voPage.setRecords(voList);
        } else {
            voPage.setRecords(Collections.emptyList());
        }
        return voPage;
    }

    public void exportSignupCsv(String contestKey, HttpServletResponse response) throws StatusFailException, IOException {
        String targetContestKey = resolveTargetContestKey(contestKey);

        QueryWrapper<ContestSignup> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("contest_key", targetContestKey)
                .orderByAsc("gmt_create")
                .orderByAsc("id");
        List<ContestSignup> signups = contestSignupEntityService.list(queryWrapper);
        Map<String, UserInfo> userMap = loadUserInfoMap(signups);

        ZoneId zoneId = contestSignupConfig.resolveZoneId();
        String csvText = buildCsvContent(signups, userMap, zoneId);

        String safeKey = targetContestKey.replaceAll("[^a-zA-Z0-9._-]", "_");
        String encodedFileName = URLEncoder.encode("contest_signup_" + safeKey + ".csv", "UTF-8")
                .replaceAll("\\+", "%20");

        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-disposition", "attachment;filename=" + encodedFileName);

        OutputStream out = response.getOutputStream();
        out.write(UTF8_BOM);
        out.write(csvText.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    public String buildCsvContent(List<ContestSignup> signups, Map<String, UserInfo> userMap, ZoneId zoneId) {
        StringBuilder sb = new StringBuilder(256);
        sb.append(CSV_HEADER).append("\r\n");
        if (CollectionUtils.isEmpty(signups)) {
            return sb.toString();
        }
        ZoneId effectiveZone = zoneId != null ? zoneId : ZoneId.of("Asia/Shanghai");
        for (ContestSignup item : signups) {
            UserInfo user = userMap != null ? userMap.get(item.getUid()) : null;
            String username = (user != null && StrUtil.isNotBlank(user.getUsername()))
                    ? user.getUsername() : item.getUsername();
            String email = (user != null && item.getUid() != null) ? StrUtil.nullToEmpty(user.getEmail()) : "";
            String rankFlag = Boolean.TRUE.equals(item.getShowOnPublicRank()) ? "1" : "0";
            String createdStr = item.getGmtCreate() != null
                    ? ContestSignupConfig.formatTime(item.getGmtCreate(), effectiveZone) : "";

            sb.append(escapeCsvCell(item.getUid(), true)).append(',')
                    .append(escapeCsvCell(username, true)).append(',')
                    .append(escapeCsvCell(email, true)).append(',')
                    .append(escapeCsvCell(item.getQqNumber(), false)).append(',')
                    .append(escapeCsvCell(item.getRealname(), true)).append(',')
                    .append(escapeCsvCell(item.getStudentId(), false)).append(',')
                    .append(escapeCsvCell(item.getCollege(), true)).append(',')
                    .append(escapeCsvCell(item.getMajorClass(), true)).append(',')
                    .append(escapeCsvCell(rankFlag, false)).append(',')
                    .append(escapeCsvCell(createdStr, false))
                    .append("\r\n");
        }
        return sb.toString();
    }

    public static String escapeCsvCell(String raw, boolean sanitizeFormula) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String value = raw;
        if (sanitizeFormula) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private AccountProfile requireCurrentProfile() throws StatusForbiddenException {
        AccountProfile profile;
        try {
            profile = ShiroUtils.getProfile();
        } catch (Exception e) {
            profile = null;
        }
        if (profile == null || StrUtil.isBlank(profile.getUid()) || StrUtil.isBlank(profile.getUsername())) {
            throw new StatusForbiddenException("请您先登录主站账号！");
        }
        return profile;
    }

    private String requireSignupOpen() throws StatusFailException {
        ContestSignupConfig.WindowEvaluation evaluation = contestSignupConfig.evaluate();
        if (!evaluation.isOpen()) {
            throw new StatusFailException(StrUtil.isNotBlank(evaluation.getMessage())
                    ? evaluation.getMessage() : "当前校赛报名未开放");
        }
        return contestSignupConfig.getContestKey().trim();
    }

    private String resolveTargetContestKey(String requestedKey) throws StatusFailException {
        String key = StrUtil.isNotBlank(requestedKey)
                ? requestedKey.trim()
                : StrUtil.trim(contestSignupConfig.getContestKey());
        if (StrUtil.isBlank(key)) {
            throw new StatusFailException("未配置当前校赛活动标识 contest_key");
        }
        return key;
    }

    private ContestSignup findByContestAndUid(String contestKey, String uid) {
        QueryWrapper<ContestSignup> wrapper = new QueryWrapper<>();
        wrapper.eq("contest_key", contestKey)
                .eq("uid", uid);
        return contestSignupEntityService.getOne(wrapper, false);
    }

    private Map<String, UserInfo> loadUserInfoMap(List<ContestSignup> signups) {
        if (CollectionUtils.isEmpty(signups)) {
            return Collections.emptyMap();
        }
        List<String> uids = signups.stream()
                .map(ContestSignup::getUid)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (uids.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, UserInfo> result = new HashMap<>(uids.size());
        for (int i = 0; i < uids.size(); i += USER_BATCH_SIZE) {
            List<String> subList = new ArrayList<>(uids.subList(i, Math.min(i + USER_BATCH_SIZE, uids.size())));
            QueryWrapper<UserInfo> userQuery = new QueryWrapper<>();
            userQuery.select("uuid", "username", "email").in("uuid", subList);
            List<UserInfo> users = userInfoEntityService.list(userQuery);
            if (!CollectionUtils.isEmpty(users)) {
                for (UserInfo u : users) {
                    result.put(u.getUuid(), u);
                }
            }
        }
        return result;
    }

    private ContestSignupStatusVO buildBaseStatusVO(ContestSignupConfig.WindowEvaluation evaluation) {
        String title = StrUtil.isNotBlank(contestSignupConfig.getTitle())
                ? contestSignupConfig.getTitle().trim()
                : "校赛报名";
        return new ContestSignupStatusVO()
                .setContestKey(StrUtil.trim(contestSignupConfig.getContestKey()))
                .setTitle(title)
                .setEnabled(Boolean.TRUE.equals(contestSignupConfig.getEnabled()))
                .setOpen(evaluation.isOpen())
                .setState(evaluation.getState())
                .setStatusMessage(evaluation.getMessage())
                .setStartTime(evaluation.getStartTime())
                .setEndTime(evaluation.getEndTime())
                .setSignedUp(false)
                .setColleges(ContestSignupValidator.ALLOWED_COLLEGE_LIST);
    }

    private ContestSignupVO toVO(ContestSignup entity, UserInfo userInfo) {
        String username = (userInfo != null && StrUtil.isNotBlank(userInfo.getUsername()))
                ? userInfo.getUsername() : entity.getUsername();
        String email = userInfo != null ? userInfo.getEmail() : null;
        return new ContestSignupVO()
                .setId(entity.getId())
                .setContestKey(entity.getContestKey())
                .setUid(entity.getUid())
                .setUsername(username)
                .setEmail(email)
                .setQqNumber(entity.getQqNumber())
                .setRealname(entity.getRealname())
                .setStudentId(entity.getStudentId())
                .setCollege(entity.getCollege())
                .setMajorClass(entity.getMajorClass())
                .setShowOnPublicRank(Boolean.TRUE.equals(entity.getShowOnPublicRank()))
                .setGmtCreate(entity.getGmtCreate())
                .setGmtModified(entity.getGmtModified());
    }
}
