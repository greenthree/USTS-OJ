package top.hcode.hoj.controller.oj;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.shiro.authz.annotation.Logical;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import top.hcode.hoj.annotation.AnonApi;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.ContestSignupDTO;
import top.hcode.hoj.pojo.vo.ContestSignupStatusVO;
import top.hcode.hoj.pojo.vo.ContestSignupVO;
import top.hcode.hoj.service.oj.ContestSignupService;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 校赛报名独立 Controller（含选手端报名闭环接口与管理员名单查询/导出接口）
 */
@RestController
@RequestMapping("/api")
public class ContestSignupController {

    @Autowired
    private ContestSignupService contestSignupService;

    /**
     * 获取当前校赛报名活动开放状态与基础配置（未登录可访问）
     */
    @GetMapping("/contest-signup/config")
    @AnonApi
    public CommonResult<ContestSignupStatusVO> getPublicConfig() {
        return contestSignupService.getPublicConfig();
    }

    /**
     * 获取当前登录用户的校赛报名状态与已提交回执
     */
    @GetMapping("/contest-signup/me")
    @RequiresAuthentication
    public CommonResult<ContestSignupStatusVO> getMySignupStatus() {
        return contestSignupService.getMySignupStatus();
    }

    /**
     * 提交校赛报名
     */
    @PostMapping("/contest-signup")
    @RequiresAuthentication
    public CommonResult<ContestSignupVO> submitSignup(@Validated @RequestBody ContestSignupDTO contestSignupDto) {
        return contestSignupService.submitSignup(contestSignupDto);
    }

    /**
     * 修改校赛报名信息
     */
    @PutMapping("/contest-signup")
    @RequiresAuthentication
    public CommonResult<ContestSignupVO> updateSignup(@Validated @RequestBody ContestSignupDTO contestSignupDto) {
        return contestSignupService.updateSignup(contestSignupDto);
    }

    /**
     * 撤销校赛报名
     */
    @DeleteMapping("/contest-signup")
    @RequiresAuthentication
    public CommonResult<Void> cancelSignup() {
        return contestSignupService.cancelSignup();
    }

    /**
     * 管理员分页查询当前活动报名名单
     */
    @GetMapping("/admin/contest-signup/list")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin"}, logical = Logical.OR)
    public CommonResult<IPage<ContestSignupVO>> getAdminSignupPage(
            @RequestParam(value = "currentPage", required = false) Integer currentPage,
            @RequestParam(value = "limit", required = false) Integer limit,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "college", required = false) String college,
            @RequestParam(value = "contestKey", required = false) String contestKey) {
        return contestSignupService.getAdminSignupPage(currentPage, limit, keyword, college, contestKey);
    }

    /**
     * 管理员导出当前活动报名名单为 UTF-8（带 BOM）CSV
     */
    @GetMapping("/admin/contest-signup/export")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "admin"}, logical = Logical.OR)
    public void exportSignupCsv(
            @RequestParam(value = "contestKey", required = false) String contestKey,
            HttpServletResponse response) throws StatusFailException, IOException {
        contestSignupService.exportSignupCsv(contestKey, response);
    }
}
