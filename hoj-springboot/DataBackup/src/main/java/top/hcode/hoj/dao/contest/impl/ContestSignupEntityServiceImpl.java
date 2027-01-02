package top.hcode.hoj.dao.contest.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.dao.contest.ContestSignupEntityService;
import top.hcode.hoj.mapper.ContestSignupMapper;
import top.hcode.hoj.pojo.entity.contest.ContestSignup;

/**
 * 校赛报名实体服务实现类
 */
@Service
public class ContestSignupEntityServiceImpl extends ServiceImpl<ContestSignupMapper, ContestSignup> implements ContestSignupEntityService {

}
