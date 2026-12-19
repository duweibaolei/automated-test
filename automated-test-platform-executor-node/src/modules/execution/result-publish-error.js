/**
 * 执行结果发布异常
 * 用于区分 runner 自身异常与 MQ 投递异常，不改变原始异常文本
 *
 * @Author ByDWL
 */

import {toErrorText} from '../../shared/error-message.js'

export class ResultPublishError extends Error {
    /**
     * @param {unknown} cause 原始发布异常
     */
    constructor(cause) {
        super(toErrorText(cause), {cause})
        this.name = 'ResultPublishError'
    }
}
