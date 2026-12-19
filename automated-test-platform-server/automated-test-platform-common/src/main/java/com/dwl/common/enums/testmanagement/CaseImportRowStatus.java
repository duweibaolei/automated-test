package com.dwl.common.enums.testmanagement;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用例导入行状态枚举
 *
 * @Author ByDWL
 */
@Schema(description = "用例导入行状态枚举")
public enum CaseImportRowStatus {

    /**
     * 校验通过且无同名冲突，可写入
     */
    VALID,

    /**
     * 与人工参与维护的同名用例冲突，建议更新
     */
    SUGGEST_UPDATE,

    /**
     * 与纯自动生成的同名用例冲突
     */
    DUPLICATE_AUTO,

    /**
     * 行级校验失败
     */
    INVALID

}
