package top.hcode.hoj.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;
import top.hcode.hoj.pojo.entity.contest.ContestSignup;

/**
 * 校赛报名 Mapper 接口
 */
@Mapper
@Repository
public interface ContestSignupMapper extends BaseMapper<ContestSignup> {

}
