/**
 * @file vue_template.h
 * Vue 模板块组件依赖扫描接口
 *
 * @Author ByDWL
 */

#ifndef ATP_ENGINE_IMPACT_EXTRACT_VUE_TEMPLATE_H
#define ATP_ENGINE_IMPACT_EXTRACT_VUE_TEMPLATE_H

#include "impact_extract.h"

#ifdef __cplusplus
extern "C" {
#endif

/**
 * 扫描 template 块中的组件标签与动态 is 字符串
 *
 * @param context 提取上下文
 * @return 0 成功，-1 内存不足
 */
int vue_scan_template(ImpactExtractContext* context);

#ifdef __cplusplus
}
#endif

#endif /* ATP_ENGINE_IMPACT_EXTRACT_VUE_TEMPLATE_H */
