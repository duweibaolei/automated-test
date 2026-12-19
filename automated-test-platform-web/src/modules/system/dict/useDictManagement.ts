/**
 * 字典管理请求编排
 * 职责：组合字典类型与字典数据两个 composable，串联「选中类型 → 加载数据项」联动
 *
 * @Author ByDWL
 */
export function useDictManagement() {
    const dictTypes = useDictTypes()
    const dictData = useDictData(dictTypes.selectedTypeId)

    watch(dictTypes.selectedTypeId, (id) => {
        if (id === null) {
            dictData.reset()
            return
        }
        void dictData.loadDetail(id)
    })

    onMounted(() => {
        void dictTypes.loadTypes()
    })

    return {dictTypes, dictData}
}
