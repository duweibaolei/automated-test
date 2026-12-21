/**
 * 质量报告中心 ECharts 图表配置
 *
 * @Author ByDWL
 */
import {
    COLOR_CHART_AXIS,
    COLOR_CHART_SPLIT,
    COLOR_DANGER,
    COLOR_PRIMARY,
    COLOR_PRIMARY_AREA,
    COLOR_SUCCESS,
    COLOR_WARNING
} from '@/constants/theme'
import {LINK_NODE_STATUS} from '@/constants/status'

// 趋势图 Y 轴下限按数据自适应：取最小值向下落到 10 的倍数，低于固定下限的数据点不再被裁掉；空数据交给 ECharts 自适应
function trendYMin(values: number[]): number | undefined {
    if (values.length === 0) {
        return undefined
    }
    const min = Math.min(...values)
    return Math.max(0, Math.floor((min - 5) / 10) * 10)
}

// 构造通过率趋势图配置
export function buildPassRateTrendOption(trend: PassRateTrendPoint[]): EChartsOption {
    return {
        tooltip: {trigger: 'axis'},
        grid: {left: 44, right: 18, top: 30, bottom: 32},
        xAxis: {
            type: 'category',
            boundaryGap: false,
            data: trend.map((item) => item.date),
            axisLine: {lineStyle: {color: COLOR_CHART_AXIS}},
        },
        yAxis: {
            type: 'value',
            min: trendYMin(trend.map((item) => item.passRate)),
            max: 100,
            axisLabel: {formatter: '{value}%'},
            splitLine: {lineStyle: {color: COLOR_CHART_SPLIT}},
        },
        series: [
            {
                name: '通过率',
                type: 'line',
                smooth: true,
                symbolSize: 6,
                data: trend.map((item) => item.passRate),
                itemStyle: {color: COLOR_PRIMARY},
                lineStyle: {width: 2},
                areaStyle: {color: COLOR_PRIMARY_AREA},
            },
        ],
    }
}

// 构造质量趋势图配置
export function buildQualityTrendOption(trend: QualityTrendPoint[]): EChartsOption {
    return {
        tooltip: {trigger: 'axis'},
        legend: {data: ['通过率', '自动化率'], right: 0, top: 0},
        grid: {left: 44, right: 18, top: 40, bottom: 32},
        xAxis: {
            type: 'category',
            boundaryGap: false,
            data: trend.map((item) => item.statDate.slice(5)),
            axisLine: {lineStyle: {color: COLOR_CHART_AXIS}},
        },
        yAxis: {
            type: 'value',
            min: trendYMin([
                ...trend.map((item) => item.passRate),
                ...trend.map((item) => percentOf(item.autoCases, item.executedCases)),
            ]),
            max: 100,
            axisLabel: {formatter: '{value}%'},
            splitLine: {lineStyle: {color: COLOR_CHART_SPLIT}},
        },
        series: [
            {
                name: '通过率',
                type: 'line',
                smooth: true,
                data: trend.map((item) => item.passRate),
                itemStyle: {color: COLOR_PRIMARY},
            },
            {
                name: '自动化率',
                type: 'line',
                smooth: true,
                data: trend.map((item) => percentOf(item.autoCases, item.executedCases)),
                itemStyle: {color: COLOR_SUCCESS},
            },
        ],
    }
}

// 构造用例来源分布图配置
export function buildSourceDistributionOption(sources: CaseSourceDistribution[]): EChartsOption {
    return {
        tooltip: {trigger: 'item', formatter: '{b}: {c} ({d}%)'},
        legend: {bottom: 0},
        series: [
            {
                name: '用例来源',
                type: 'pie',
                radius: ['45%', '70%'],
                center: ['50%', '45%'],
                label: {formatter: '{b}\n{d}%'},
                data: sources.map((item) => ({name: item.name, value: item.value})),
            },
        ],
    }
}

// 链路节点颜色
export function nodeColor(node: LinkAnalysisNode): string {
    if (node.status === LINK_NODE_STATUS.PASSED) {
        return COLOR_SUCCESS
    }
    return node.status === LINK_NODE_STATUS.WARNING ? COLOR_WARNING : COLOR_DANGER
}
