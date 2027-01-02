package top.hcode.hoj.pojo.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * 校赛报名记录回执与管理端展示 VO
 */
@Data
@Accessors(chain = true)
public class ContestSignupVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String contestKey;

    private String uid;

    private String username;

    private String email;

    private String qqNumber;

    private String realname;

    private String studentId;

    private String college;

    private String majorClass;

    private Boolean showOnPublicRank;

    private Date gmtCreate;

    private Date gmtModified;
}
