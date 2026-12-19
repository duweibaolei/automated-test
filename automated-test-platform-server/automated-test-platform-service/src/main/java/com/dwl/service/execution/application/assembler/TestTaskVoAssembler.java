package com.dwl.service.execution.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.dwl.model.domain.execution.port.testcase.TestCaseInfo;
import com.dwl.service.execution.application.vo.task.TaskCaseVO;
import com.dwl.service.execution.application.vo.task.TestTaskDetailVO;
import com.dwl.service.execution.application.vo.task.TestTaskVO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 测试任务视图对象装配器
 * <p>
 * 集中任务实体到 VO 的映射，避免分页与详情两处重复
 *
 * @Author ByDWL
 */
@Schema(description = """
        测试任务视图对象装配器
        
        集中任务实体到 VO 的映射，避免分页与详情两处重复
        """)
public final class TestTaskVoAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private TestTaskVoAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 任务实体转列表视图对象
     *
     * @param task 任务聚合根
     * @return 任务视图对象
     */
    public static TestTaskVO toVO(TestTask task) {
        return BeanCopyUtils.copy(task, TestTaskVO.class);
    }

    /**
     * 任务实体转详情视图对象
     *
     * @param task  任务聚合根
     * @param cases 关联用例列表
     * @return 任务详情视图对象
     */
    public static TestTaskDetailVO toDetailVO(TestTask task, List<TaskCaseVO> cases) {
        return BeanCopyUtils.copy(task, TestTaskDetailVO.class,
                (source, target) -> target.setCases(cases));
    }

    /**
     * 关联用例转视图对象
     *
     * @param caseId 用例 ID
     * @param info   用例信息，可为 null
     * @return 关联用例视图对象
     */
    public static TaskCaseVO toCaseVO(Long caseId, TestCaseInfo info) {
        return TaskCaseVO.builder()
                .caseId(caseId)
                .caseNo(Objects.isNull(info) ? null : info.caseNo())
                .caseName(Objects.isNull(info) ? null : info.caseName())
                .status(Objects.isNull(info) ? null : info.status())
                .build();
    }

    /**
     * 用例信息列表转 ID 到信息的映射
     *
     * @param infos 用例信息列表
     * @return ID 到用例信息的映射
     */
    public static Map<Long, TestCaseInfo> toCaseInfoMap(List<TestCaseInfo> infos) {
        return infos.stream().collect(Collectors.toMap(TestCaseInfo::id, info -> info,
                (existing, ignored) -> existing));
    }
}
