package top.hcode.hoj.service.oj.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.stereotype.Service;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.exception.StatusForbiddenException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.common.result.ResultStatus;
import top.hcode.hoj.manager.oj.ContestSignupManager;
import top.hcode.hoj.pojo.dto.ContestSignupDTO;
import top.hcode.hoj.pojo.vo.ContestSignupStatusVO;
import top.hcode.hoj.pojo.vo.ContestSignupVO;
import top.hcode.hoj.service.oj.ContestSignupService;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 校赛报名 Service 实现类
 */
@Service
public class ContestSignupServiceImpl implements ContestSignupService {

    @Resource
    private ContestSignupManager contestSignupManager;

    @Override
    public CommonResult<ContestSignupStatusVO> getPublicConfig() {
        return CommonResult.successResponse(contestSignupManager.getPublicConfig());
    }

    @Override
    public CommonResult<ContestSignupStatusVO> getMySignupStatus() {
        try {
            return CommonResult.successResponse(contestSignupManager.getMySignupStatus());
        } catch (StatusForbiddenException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.FORBIDDEN);
        }
    }

    @Override
    public CommonResult<ContestSignupVO> submitSignup(ContestSignupDTO dto) {
        try {
            return CommonResult.successResponse(contestSignupManager.submitSignup(dto));
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        } catch (StatusForbiddenException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.FORBIDDEN);
        }
    }

    @Override
    public CommonResult<ContestSignupVO> updateSignup(ContestSignupDTO dto) {
        try {
            return CommonResult.successResponse(contestSignupManager.updateSignup(dto));
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        } catch (StatusForbiddenException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.FORBIDDEN);
        }
    }

    @Override
    public CommonResult<Void> cancelSignup() {
        try {
            contestSignupManager.cancelSignup();
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        } catch (StatusForbiddenException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.FORBIDDEN);
        }
    }

    @Override
    public CommonResult<IPage<ContestSignupVO>> getAdminSignupPage(Integer currentPage,
                                                                   Integer limit,
                                                                   String keyword,
                                                                   String college,
                                                                   String contestKey) {
        try {
            return CommonResult.successResponse(
                    contestSignupManager.getAdminSignupPage(currentPage, limit, keyword, college, contestKey));
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @Override
    public void exportSignupCsv(String contestKey, HttpServletResponse response) throws StatusFailException, IOException {
        contestSignupManager.exportSignupCsv(contestKey, response);
    }
}
