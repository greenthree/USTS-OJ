package top.hcode.hoj.pojo.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 校赛报名提交/修改入参 DTO
 * 注意：不包含 uid / username，用户身份严格由后端 Shiro 登录态解析
 */
@Data
@Accessors(chain = true)
public class ContestSignupDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "QQ号不能为空")
    @Pattern(regexp = "^\\s*\\d{5,12}\\s*$", message = "QQ号需为5-12位数字")
    private String qqNumber;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 64, message = "姓名长度不能超过64个字符")
    private String realname;

    @NotBlank(message = "学号不能为空")
    @Pattern(regexp = "^\\s*\\d{6,20}\\s*$", message = "学号需为6-20位数字")
    private String studentId;

    @NotBlank(message = "请选择学院")
    @Size(max = 64, message = "学院名称长度超出限制")
    private String college;

    @NotBlank(message = "专业班级不能为空")
    @Size(max = 100, message = "专业班级长度不能超过100个字符")
    private String majorClass;

    /**
     * 公开榜单展示我的 OJ 账号（未传时默认 true）
     */
    private Boolean showOnPublicRank;
}
