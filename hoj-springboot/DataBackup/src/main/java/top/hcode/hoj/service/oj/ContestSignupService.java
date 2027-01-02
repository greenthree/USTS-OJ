package top.hcode.hoj.service.oj;

import com.baomidou.mybatisplus.core.metadata.IPage;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.ContestSignupDTO;
import top.hcode.hoj.pojo.vo.ContestSignupStatusVO;
import top.hcode.hoj.pojo.vo.ContestSignupVO;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 校赛报名 Service 接口
 */
public interface ContestSignupService {

    CommonResult<ContestSignupStatusVO> getPublicConfig();

    CommonResult<ContestSignupStatusVO> getMySignupStatus();

    CommonResult<ContestSignupVO> submitSignup(ContestSignupDTO dto);

    CommonResult<ContestSignupVO> updateSignup(ContestSignupDTO dto);

    CommonResult<Void> cancelSignup();

    CommonResult<IPage<ContestSignupVO>> getAdminSignupPage(Integer currentPage,
                                                            Integer limit,
                                                            String keyword,
                                                            String college,
                                                            String contestKey);

    void exportSignupCsv(String contestKey, HttpServletResponse response) throws StatusFailException, IOException;
}
