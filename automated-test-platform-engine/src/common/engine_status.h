/**
 * @file engine_status.h
 * 引擎通用结果码定义，数值与 HTTP 状态码保持一致。
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_STATUS_H
#define ATP_ENGINE_STATUS_H

#ifdef __cplusplus
extern "C" {
#endif

/** 引擎通用结果码 */
typedef enum EngineStatusCode {
    ENGINE_OK = 200,                  /**< 成功 */
    ENGINE_BAD_REQUEST = 400,         /**< 请求参数错误 */
    ENGINE_UNAUTHORIZED = 401,        /**< 凭证或权限失败 */
    ENGINE_NOT_FOUND = 404,           /**< 仓库修订或资源不存在 */
    ENGINE_UNPROCESSABLE_ENTITY = 422, /**< 修订无法解析为目标对象 */
    ENGINE_REQUEST_CANCELLED = 499,    /**< 请求被取消或超时中断 */
    ENGINE_INTERNAL_ERROR = 500,      /**< 引擎内部错误 */
    ENGINE_NOT_IMPLEMENTED = 501,     /**< 当前构建不支持 */
    ENGINE_BAD_GATEWAY = 502          /**< 远端仓库访问失败 */
} EngineStatusCode;

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_STATUS_H */
