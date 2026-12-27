"""
记忆候选生成器
从风险与根因结果生成去重后的记忆候选。

@Author ByDWL
"""

from collections.abc import Sequence
from pathlib import PurePosixPath

from app.agents.contracts.enums.task_status import TaskStatus
from app.agents.contracts.memory import MemoryCandidate
from app.agents.contracts.output.outcome import SubTaskOutcome
from app.core.constants.prompts import (
    MEMORY_PATTERN_KEY_MAX_CHARS,
    MEMORY_PATTERN_VALUE_MAX_CHARS,
)
from app.models.risk.result import RiskAssessmentResult
from app.models.root_cause.result import RootCauseResult

"""
记忆范围未知时的占位值
"""
_UNKNOWN_SCOPE = "unknown"

"""
记忆范围保留的目录层级数
"""
_SCOPE_DIRECTORY_LEVELS = 2


def build_memory_candidates(
    outcomes: Sequence[SubTaskOutcome], changed_files: Sequence[str] = ()
) -> list[MemoryCandidate]:
    """
    生成记忆候选（v1 仅风险与根因）
    风险类记忆的 patternKey 追加模块名（目录末两级）或文件类型，避免不同模块的同一风险等级
    被折叠成一条。

    参数：
        outcomes: 子任务结果
        changed_files: 本次变更文件

    返回：
        list[MemoryCandidate]: 记忆候选
    """
    candidates: list[MemoryCandidate] = []
    seen: set[tuple[str, str]] = set()
    scope = _derive_scope(changed_files)
    for outcome in outcomes:
        if outcome.status is not TaskStatus.SUCCESS or outcome.result is None:
            continue
        candidate = _candidate_from_result(outcome.result, scope)
        if candidate is None:
            continue
        dedupe_key = (candidate.source_type, candidate.pattern_key)
        if dedupe_key in seen:
            continue
        seen.add(dedupe_key)
        candidates.append(candidate)
    return candidates


def _derive_scope(changed_files: Sequence[str]) -> str:
    """
    从变更文件派生记忆范围
    取首个可解析文件的目录末两级作为模块名；文件无目录时退回文件类型（type:扩展名），
    无可用文件时返回 unknown。

    参数：
        changed_files: 变更文件

    返回：
        str: 记忆范围
    """
    for raw in changed_files:
        path = PurePosixPath(raw.strip().replace("\\", "/"))
        if not path.name:
            continue
        parent_parts = path.parent.parts
        if parent_parts and parent_parts != (".",):
            return "/".join(parent_parts[-_SCOPE_DIRECTORY_LEVELS:])
        suffix = path.suffix.lstrip(".")
        if suffix:
            return f"type:{suffix.lower()}"
        return f"file:{path.name}"
    return _UNKNOWN_SCOPE


def _candidate_from_result(result: object, scope: str) -> MemoryCandidate | None:
    """
    从能力结果生成记忆候选

    参数：
        result: 能力结果
        scope: 记忆范围（模块名或文件类型）

    返回：
        MemoryCandidate | None: 记忆候选，非风险/根因结果返回 None
    """
    if isinstance(result, RiskAssessmentResult):
        pattern_key = f"{result.risk_level.value}|{scope}"
        pattern_value = result.recommendation[:MEMORY_PATTERN_VALUE_MAX_CHARS]
        if not pattern_value:
            return None
        return MemoryCandidate(
            memory_type="risk_assessment",
            source_type="risk_analysis",
            pattern_key=pattern_key,
            pattern_value=pattern_value,
        )
    if isinstance(result, RootCauseResult):
        pattern_key = result.error_message[:MEMORY_PATTERN_KEY_MAX_CHARS]
        pattern_value = result.root_cause[:MEMORY_PATTERN_VALUE_MAX_CHARS]
        if not pattern_key or not pattern_value:
            return None
        return MemoryCandidate(
            memory_type="root_cause",
            source_type="root_cause",
            pattern_key=pattern_key,
            pattern_value=pattern_value,
        )
    return None
