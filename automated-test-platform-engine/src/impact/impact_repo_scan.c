/**
 * @file impact_repo_scan.c
 * 仓库树扫描与路径索引构建实现
 * <p>
 * 只从分支树收集受支持语言的 blob 路径，不负责克隆、修订解析和文件读取。
 * </p>
 *
 * @Author ByDWL
 */

#include "impact_repo_scan.h"
#include "impact_constants.h"

#if defined(ATP_HAVE_LIBGIT2)

#include <stdio.h>
#include <string.h>

#include "impact_language.h"

/**
 * 树遍历上下文
 */
typedef struct {
    ImpactPathIndex* paths;             /**< 路径索引 */
    int limit_reached;                  /**< 是否达到文件上限 */
} WalkContext;

/**
 * 树遍历回调：只收集支持语言的 blob
 *
 * @param root 目录
 * @param entry 条目
 * @param payload 上下文
 * @return 0 继续
 */
static int collect_tree_entry(const char* root, const git_tree_entry* entry, void* payload) {
    WalkContext* context = (WalkContext*)payload;
    const char* name;
    char path[ATP_BUFFER_SIZE_MEDIUM];

    if (context == NULL || context->paths == NULL || entry == NULL) {
        return 0;
    }
    if (context->limit_reached) {
        return 0;
    }
    if (git_tree_entry_type(entry) != GIT_OBJECT_BLOB) {
        return 0;
    }
    if (git_tree_entry_filemode(entry) == GIT_FILEMODE_LINK) {
        return 0;
    }

    name = git_tree_entry_name(entry);
    if (name == NULL) {
        return 0;
    }
    if (root == NULL || root[0] == '\0') {
        path[0] = '\0';
        (void)snprintf(path, sizeof(path), "%s", name);
    } else {
        const size_t root_length = strlen(root);

        // GIT_TREEWALK_PRE 的 root 以 '/' 结尾
        if (root[root_length - 1U] == '/') {
            (void)snprintf(path, sizeof(path), "%s%s", root, name);
        } else {
            (void)snprintf(path, sizeof(path), "%s/%s", root, name);
        }
    }

    if (!impact_language_is_supported(path)) {
        return 0;
    }
    if (context->paths->count >= IMPACT_MAX_FILES) {
        context->limit_reached = 1;
        return 0;
    }

    (void)impact_path_index_add(context->paths, path);
    return 0;
}

/**
 * 遍历仓库树并收集受支持语言的文件路径
 *
 * @param tree 分支树
 * @param paths 路径索引
 */
void impact_repo_collect_tree_paths(git_tree* tree, ImpactPathIndex* paths) {
    WalkContext context;

    context.paths = paths;
    context.limit_reached = 0;
    (void)git_tree_walk(tree, GIT_TREEWALK_PRE, collect_tree_entry, &context);
}

#endif /* ATP_HAVE_LIBGIT2 */
