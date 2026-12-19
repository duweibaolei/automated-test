package com.dwl.dao.execution.mapper.execution;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.execution.entity.ExecutionResultFailure;
import org.apache.ibatis.annotations.Mapper;

/**
 * 执行结果受理失败记录 Mapper
 * <p>
 * 只做失败记录的插入与查询，记录写入使用独立事务，不参与结果受理事务
 *
 * @Author ByDWL
 */
@Mapper
public interface ExecutionResultFailureMapper extends BaseMapper<ExecutionResultFailure> {
}
