package top.hcode.hoj.validator;

import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Component;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.pojo.dto.ContestSignupDTO;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 校赛报名入参业务校验器（含苏州科技大学 19 个校内学院白名单）
 */
@Component
public class ContestSignupValidator {

    public static final List<String> ALLOWED_COLLEGE_LIST = Collections.unmodifiableList(Arrays.asList(
            "建筑与城市规划学院",
            "环境科学与工程学院",
            "土木工程学院",
            "电子与信息工程学院",
            "商学院",
            "文学院",
            "社会发展与公共管理学院",
            "马克思主义学院",
            "教育学院",
            "数学科学学院",
            "物理科学与技术学院",
            "化学与生命科学学院",
            "材料科学与工程学院",
            "艺术学院",
            "外国语学院",
            "音乐学院",
            "机械工程学院",
            "地理科学与测绘工程学院",
            "国际教育学院"
    ));

    public static final Set<String> ALLOWED_COLLEGE_SET =
            Collections.unmodifiableSet(new LinkedHashSet<>(ALLOWED_COLLEGE_LIST));

    private static final Pattern QQ_PATTERN = Pattern.compile("^\\d{5,12}$");
    private static final Pattern STUDENT_ID_PATTERN = Pattern.compile("^\\d{6,20}$");
    private static final Pattern CONTROL_CHAR_PATTERN = Pattern.compile("[\\p{Cntrl}]");

    public void validateAndNormalize(ContestSignupDTO dto) throws StatusFailException {
        if (dto == null) {
            throw new StatusFailException("报名参数不能为空");
        }

        String qqNumber = StrUtil.trim(dto.getQqNumber());
        if (StrUtil.isBlank(qqNumber) || !QQ_PATTERN.matcher(qqNumber).matches()) {
            throw new StatusFailException("QQ号格式不正确，请输入5-12位数字");
        }

        String rawRealname = dto.getRealname();
        if (rawRealname != null && CONTROL_CHAR_PATTERN.matcher(rawRealname).find()) {
            throw new StatusFailException("姓名格式不正确（长度不超过64个字符且不含控制字符）");
        }
        String realname = StrUtil.trim(rawRealname);
        if (StrUtil.isBlank(realname)) {
            throw new StatusFailException("姓名不能为空");
        }
        if (realname.length() > 64) {
            throw new StatusFailException("姓名格式不正确（长度不超过64个字符且不含控制字符）");
        }

        String studentId = StrUtil.trim(dto.getStudentId());
        if (StrUtil.isBlank(studentId) || !STUDENT_ID_PATTERN.matcher(studentId).matches()) {
            throw new StatusFailException("学号格式不正确，请输入6-20位数字");
        }

        String college = StrUtil.trim(dto.getCollege());
        if (StrUtil.isBlank(college) || !ALLOWED_COLLEGE_SET.contains(college)) {
            throw new StatusFailException("请选择有效的苏州科技大学校内学院");
        }

        String rawMajorClass = dto.getMajorClass();
        if (rawMajorClass != null && CONTROL_CHAR_PATTERN.matcher(rawMajorClass).find()) {
            throw new StatusFailException("专业班级格式不正确（长度不超过100个字符且不含控制字符）");
        }
        String majorClass = StrUtil.trim(rawMajorClass);
        if (StrUtil.isBlank(majorClass)) {
            throw new StatusFailException("专业班级不能为空");
        }
        if (majorClass.length() > 100) {
            throw new StatusFailException("专业班级格式不正确（长度不超过100个字符且不含控制字符）");
        }

        dto.setQqNumber(qqNumber)
                .setRealname(realname)
                .setStudentId(studentId)
                .setCollege(college)
                .setMajorClass(majorClass)
                .setShowOnPublicRank(dto.getShowOnPublicRank() == null ? Boolean.TRUE : dto.getShowOnPublicRank());
    }
}
