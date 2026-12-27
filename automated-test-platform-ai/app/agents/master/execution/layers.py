"""
任务拓扑分层
按 depends_on 把可运行任务分成拓扑层；分层遇到环时回退为整体并行。

@Author ByDWL
"""

from app.agents.contracts.output.plan import SubTask


def layer_tasks(tasks: list[SubTask]) -> list[list[SubTask]]:
    """
    按 depends_on 把可运行任务分成拓扑层
    只用可运行任务之间的依赖分层；指向已跳过、未注册或不存在任务的依赖
    按已终结处理（由依赖检查统一判定失败）。分层遇到环时回退为整体并行。

    参数：
        tasks: 可运行任务列表

    返回：
        list[list[SubTask]]: 依层排序的任务组
    """
    runnable_ids = {task.task_id for task in tasks}
    deps_of = {task.task_id: [dep for dep in task.depends_on if dep in runnable_ids] for task in tasks}
    layers: list[list[SubTask]] = []
    resolved: set[str] = set()
    pending = list(tasks)
    while pending:
        ready = [task for task in pending if all(dep in resolved for dep in deps_of[task.task_id])]
        if not ready:
            return [tasks]
        layers.append(ready)
        resolved.update(task.task_id for task in ready)
        pending = [task for task in pending if task.task_id not in resolved]
    return layers
