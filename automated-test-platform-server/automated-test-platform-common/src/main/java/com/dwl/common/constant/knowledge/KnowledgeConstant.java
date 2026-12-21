package com.dwl.common.constant.knowledge;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 知识库常量
 * <p>
 * 统一维护知识库向量编码与检索使用的固定值。
 *
 * @Author ByDWL
 */
public final class KnowledgeConstant {

    /**
     * 单个 float32 向量分量字节数
     */
    public static final int EMBEDDING_FLOAT_SIZE = 4;

    private KnowledgeConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}