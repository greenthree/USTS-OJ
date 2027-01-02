package top.hcode.hoj.pojo.entity.contest;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * 校赛报名实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("contest_signup")
@ApiModel(value = "ContestSignup对象", description = "校赛报名记录")
public class ContestSignup implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "赛事活动唯一标识")
    private String contestKey;

    @ApiModelProperty(value = "主站用户UUID")
    private String uid;

    @ApiModelProperty(value = "主站用户名")
    private String username;

    @ApiModelProperty(value = "QQ号（5-12位数字）")
    private String qqNumber;

    @ApiModelProperty(value = "真实姓名")
    private String realname;

    @ApiModelProperty(value = "学号")
    private String studentId;

    @ApiModelProperty(value = "所属学院")
    private String college;

    @ApiModelProperty(value = "专业班级")
    private String majorClass;

    @ApiModelProperty(value = "公开榜单展示我的OJ账号")
    private Boolean showOnPublicRank;

    @TableField(fill = FieldFill.INSERT)
    private Date gmtCreate;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date gmtModified;
}
