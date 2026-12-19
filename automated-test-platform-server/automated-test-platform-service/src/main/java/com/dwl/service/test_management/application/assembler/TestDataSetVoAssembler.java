package com.dwl.service.test_management.application.assembler;

import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.test_management.aggregate.TestDataSet;
import com.dwl.service.test_management.application.vo.dataset.TestDataSetVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;

import java.util.Map;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;

/**
 * 测试数据集装配器
 * <p>
 * 只做领域对象与视图对象之间的字段映射，并把 dataJson 解析为键值对；解析失败时置空
 *
 * @Author ByDWL
 */
@Slf4j
@Schema(description = """
        测试数据集装配器
        
        只做领域对象与视图对象之间的字段映射，并把 dataJson 解析为键值对；解析失败时置空
        """)
public final class TestDataSetVoAssembler {

    /**
     * 私有构造函数，防止实例化
     */
    private TestDataSetVoAssembler() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 聚合根转视图对象
     *
     * @param testDataSet 测试数据集聚合根
     * @return 测试数据集视图对象
     */
    public static TestDataSetVO toVO(TestDataSet testDataSet) {
        return BeanCopyUtils.copy(testDataSet, TestDataSetVO.class, (source, target) ->
                target.setContent(parseContent(source.getDataJson())));
    }

    /**
     * 解析数据内容
     *
     * @param dataJson JSON 字符串
     * @return 键值对，解析失败返回 null
     */
    private static Map<String, Object> parseContent(String dataJson) {
        if (!StringUtils.isNotNull(dataJson)) {
            return null;
        }
        try {
            return JsonUtils.defaultMapper().readValue(dataJson, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception exception) {
            log.warn("解析测试数据集内容失败，将其置空", exception);
            return null;
        }
    }
}
