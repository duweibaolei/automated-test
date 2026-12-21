package com.dwl.common.exception.code_analysis;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 代码分析域业务异常
 * <p>
 * 代码分析域特有的业务异常类，继承自 BusinessException，
 * 用于在变更分析、Git 提交处理、影响范围分析等业务逻辑中抛出具体错误。
 *
 * @Author ByDWL
 */
@Schema(description = """
        代码分析域业务异常
        
        代码分析域特有的业务异常类，继承自 BusinessException，
        用于在变更分析、Git 提交处理、影响范围分析等业务逻辑中抛出具体错误。
        """)
public class CodeAnalysisException extends BusinessException {

    /**
     * 使用 ErrorCode 构造异常
     *
     * @param errorCode 错误码枚举
     */
    public CodeAnalysisException(ErrorCode errorCode) {
        super(errorCode);
    }

    /**
     * 使用 ErrorCode 和自定义消息构造异常
     *
     * @param errorCode 错误码枚举
     * @param message   自定义异常消息
     */
    public CodeAnalysisException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    /**
     * 使用 ErrorCode 和原因异常构造异常
     *
     * @param errorCode 错误码枚举
     * @param cause     原因异常
     */
    public CodeAnalysisException(ErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }

    /**
     * 使用 ErrorCode、自定义消息和原因异常构造异常
     *
     * @param errorCode 错误码枚举
     * @param message   自定义异常消息
     * @param cause     原因异常
     */
    public CodeAnalysisException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }

    /* ============================================================
     *  工厂方法 - 常用异常场景
     * ============================================================ */

    /**
     * 变更分析不存在异常
     *
     * @param analysisNo 分析编号
     * @return CodeAnalysisException
     */
    public static CodeAnalysisException analysisNotFound(String analysisNo) {
        return new CodeAnalysisException(ErrorCode.CHANGE_ANALYSIS_NOT_FOUND,
                "变更分析不存在：" + analysisNo);
    }

    /**
     * 变更分析状态异常
     *
     * @param currentStatus  当前状态
     * @param requiredStatus 所需状态
     * @return CodeAnalysisException
     */
    public static CodeAnalysisException analysisStatusError(String currentStatus, String requiredStatus) {
        return new CodeAnalysisException(ErrorCode.CHANGE_ANALYSIS_STATUS_ERROR,
                "变更分析状态异常：当前=" + currentStatus + ", 需要=" + requiredStatus);
    }

    /**
     * Git 仓库配置不存在异常
     *
     * @param repoId 仓库 ID
     * @return CodeAnalysisException
     */
    public static CodeAnalysisException repositoryNotFound(Long repoId) {
        return new CodeAnalysisException(ErrorCode.GIT_REPOSITORY_NOT_FOUND,
                "Git 仓库配置不存在：" + repoId);
    }

    /**
     * Git 连接失败异常
     *
     * @param repoUrl 仓库地址
     * @param reason  失败原因
     * @return CodeAnalysisException
     */
    public static CodeAnalysisException gitConnectionFailed(String repoUrl, String reason) {
        return new CodeAnalysisException(ErrorCode.GIT_CONNECTION_FAILED,
                "Git 仓库连接失败 [" + repoUrl + "]: " + reason);
    }

    /**
     * Git 提交记录不存在异常
     *
     * @param commitHash 提交哈希
     * @return 代码分析异常
     */
    public static CodeAnalysisException commitNotFound(String commitHash) {
        return new CodeAnalysisException(ErrorCode.GIT_COMMIT_NOT_FOUND,
                "Git 提交记录不存在：" + commitHash);
    }

    /**
     * 影响范围分析失败异常
     *
     * @param reason 失败原因
     * @return CodeAnalysisException
     */
    public static CodeAnalysisException affectedScopeAnalysisFailed(String reason) {
        return new CodeAnalysisException(ErrorCode.AFFECTED_SCOPE_ANALYSIS_FAILED,
                "影响范围分析失败：" + reason);
    }

    /**
     * 变更分析与提交关联不存在异常
     *
     * @param analysisId 分析 ID
     * @param commitId   Commit ID
     * @return CodeAnalysisException
     */
    public static CodeAnalysisException analysisCommitRelationNotFound(Long analysisId, Long commitId) {
        return new CodeAnalysisException(ErrorCode.ANALYSIS_COMMIT_RELATION_NOT_FOUND,
                "变更分析与提交关联不存在：analysisId=" + analysisId + ", commitId=" + commitId);
    }

}