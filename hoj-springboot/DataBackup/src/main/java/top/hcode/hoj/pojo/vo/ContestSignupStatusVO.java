package top.hcode.hoj.pojo.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 校赛报名活动状态与当前登录用户报名情况 VO
 */
@Data
@Accessors(chain = true)
public class ContestSignupStatusVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String contestKey;

    private String title;

    private Boolean enabled;

    private Boolean open;

    private String state;

    private String statusMessage;

    private String startTime;

    private String endTime;

    private String username;

    private Boolean signedUp;

    private ContestSignupVO signup;

    private List<String> colleges;
}
