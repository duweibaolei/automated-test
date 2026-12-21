/**
 * @file engine_constants.h
 * 引擎跨模块共享常量集中声明。
 * <p>
 * 分级缓冲区大小、Git 引用前缀、布尔开关字符串、路径模式等
 * 跨多个模块复用的常量统一在这里定义，避免各文件独立维护同值常量。
 * </p>
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_CONSTANTS_H
#define ATP_ENGINE_CONSTANTS_H

#ifdef __cplusplus
extern "C" {
#endif

/* ============================
 * 分级缓冲区大小
 * ============================ */

/** 小型缓冲区（错误消息、URL 脱敏、路径片段） */
#define ATP_BUFFER_SIZE_SMALL   512

/** 中型缓冲区（完整路径、补丁初始容量） */
#define ATP_BUFFER_SIZE_MEDIUM  1024

/** 大型缓冲区（探针路径 + 前缀冗余） */
#define ATP_BUFFER_SIZE_LARGE   2048

/** 修订号缓冲区 */
#define ATP_BUFFER_SIZE_REVISION 128

/** 片段/规范化名称缓冲区 */
#define ATP_BUFFER_SIZE_FRAGMENT 256

/* ============================
 * Git 引用前缀
 * ============================ */

/** 本地分支引用前缀 */
#define ATP_GIT_REF_HEADS_PREFIX       "refs/heads/"

/** 本地分支引用前缀长度 */
#define ATP_GIT_REF_HEADS_PREFIX_LENGTH 11

/** 远端 origin 分支引用前缀模板 */
#define ATP_GIT_REF_REMOTE_ORIGIN_FMT  "refs/remotes/origin/%s"

/** HEAD 引用字符串 */
#define ATP_GIT_REF_HEAD               "HEAD"

/* ============================
 * 布尔开关字符串
 * ============================ */

/** 布尔真字符串 "true" / "1" / "yes" */
#define ATP_BOOL_TRUE_STR       "true"
#define ATP_BOOL_TRUE_NUM       "1"
#define ATP_BOOL_TRUE_YES       "yes"

/** 布尔假字符串 "false" / "0" / "off" / "no" */
#define ATP_BOOL_FALSE_STR      "false"
#define ATP_BOOL_FALSE_NUM      "0"
#define ATP_BOOL_FALSE_OFF      "off"
#define ATP_BOOL_FALSE_NO       "no"

/* ============================
 * 路径与文件模式
 * ============================ */

/** 临时目录名称模式（diff） */
#define ATP_TEMP_DIR_DIFF_FMT       "atp-diff-%ld-%lld-%ld"

/** 临时目录名称模式（health 探针） */
#define ATP_TEMP_DIR_HEALTH_FMT     "atp-engine-health-%ld"

/** 仓库缓存目录名称 */
#define ATP_REPO_CACHE_DIR_NAME     "atp-engine-repo-cache"

/** 仓库缓存拉取时间标记文件 */
#define ATP_REPO_CACHE_MARKER_NAME  ".atp-cache-fetched-at"

/* ============================
 * 补丁预算与上限
 * ============================ */

/** 单文件补丁字节上限（遍历回调阶段） */
#define ATP_DIFF_PATCH_FILE_LIMIT   (256 * 1024)

/** 单次 diff 补丁总字节上限（遍历结束后裁剪） */
#define ATP_DIFF_PATCH_TOTAL_LIMIT  (2 * 1024 * 1024)

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_CONSTANTS_H */
