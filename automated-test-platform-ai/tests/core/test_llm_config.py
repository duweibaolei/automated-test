"""
结构化 LLM 配置测试
<p>
覆盖缺失回退、单密钥最简写法、多密钥选择策略、结构校验与请求构造。
</p>

@Author ByDWL
"""

import json
from pathlib import Path

import pytest

from app.clients.llm_request import LLMRequestBuilder
from app.core.config import Settings
from app.core.llm_config import ApiKeyConfig, LlmConfigProvider, load_catalog

SECRET = "unit-test-secret-key"


def _write(tmp_path: Path, payload: dict[str, object]) -> Path:
    """
    写入临时配置文件

    参数：
        tmp_path: 临时目录
        payload: 配置内容

    返回：
        Path: 配置文件路径
    """
    path = tmp_path / "llm.local.json"
    path.write_text(json.dumps(payload), encoding="utf-8")
    return path


def _catalog(
    *,
    selection: str = "default",
    keys: list[dict[str, str]] | None = None,
    default_key: str | None = "k1",
    caller_keys: dict[str, str] | None = None,
) -> dict[str, object]:
    """
    构造一份单 provider 单模型配置

    参数：
        selection: 选择策略
        keys: 密钥列表
        default_key: 默认密钥
        caller_keys: 调用方映射

    返回：
        dict[str, object]: 配置内容
    """
    model: dict[str, object] = {
        "name": "Qwen/Qwen3.8-27B",
        "keys": keys
        or [
            {"id": "k1", "key": SECRET, "owner": "owner-1"},
            {"id": "k2", "key": f"{SECRET}-2", "owner": "owner-2"},
        ],
    }
    if default_key is not None:
        model["default_key"] = default_key
    if caller_keys is not None:
        model["caller_keys"] = caller_keys
    return {
        "version": 1,
        "selection": selection,
        "active": {"provider": "modelscope", "model": "Qwen/Qwen3.8-27B"},
        "providers": [
            {
                "name": "modelscope",
                "base_url": "https://api-inference.modelscope.cn/v1",
                "models": [model],
            }
        ],
    }


class TestLoadCatalog:
    """
    加载与回退
    """

    def test_missing_file_returns_none(self, tmp_path: Path) -> None:
        """
        文件缺失时返回 None
        """
        assert load_catalog(tmp_path / "absent.json") is None

    def test_provider_without_catalog_resolves_none(self, tmp_path: Path) -> None:
        """
        未加载到配置时 resolve 返回 None
        """
        provider = LlmConfigProvider(tmp_path / "absent.json")

        assert provider.enabled is False
        assert provider.resolve() is None

    def test_minimal_single_key_form(self, tmp_path: Path) -> None:
        """
        单密钥最简写法可直接使用
        """
        path = _write(
            tmp_path,
            _catalog(keys=[{"id": "only", "key": SECRET}], default_key=None),
        )

        connection = LlmConfigProvider(path).resolve()

        assert connection is not None
        assert connection.model_name == "Qwen/Qwen3.8-27B"
        assert connection.base_url == "https://api-inference.modelscope.cn/v1"
        assert connection.api_key == SECRET
        assert connection.key_id == "only"

    def test_invalid_json_reports_without_key_material(self, tmp_path: Path) -> None:
        """
        非法 JSON 报错且不回显内容
        """
        path = tmp_path / "llm.local.json"
        path.write_text('{"version": 1, "keys": ["' + SECRET + '"', encoding="utf-8")

        with pytest.raises(RuntimeError) as exc_info:
            load_catalog(path)

        assert SECRET not in str(exc_info.value)

    def test_rejects_full_chat_completions_url(self, tmp_path: Path) -> None:
        """
        基础地址包含 /chat/completions 时校验失败
        """
        payload = _catalog()
        payload["providers"][0]["base_url"] = "https://api-inference.modelscope.cn/v1/chat/completions"  # type: ignore[index]
        path = _write(tmp_path, payload)

        with pytest.raises(RuntimeError) as exc_info:
            load_catalog(path)

        assert "/chat/completions" in str(exc_info.value)

    def test_rejects_duplicate_key_ids(self, tmp_path: Path) -> None:
        """
        密钥 id 重复时校验失败
        """
        payload = _catalog(keys=[{"id": "k1", "key": SECRET}, {"id": "k1", "key": f"{SECRET}-2"}])
        path = _write(tmp_path, payload)

        with pytest.raises(RuntimeError):
            load_catalog(path)

    def test_rejects_unknown_default_key(self, tmp_path: Path) -> None:
        """
        default_key 指向不存在的密钥时校验失败
        """
        path = _write(tmp_path, _catalog(default_key="absent"))

        with pytest.raises(RuntimeError):
            load_catalog(path)

    def test_rejects_unknown_caller_mapping(self, tmp_path: Path) -> None:
        """
        caller_keys 指向不存在的密钥时校验失败
        """
        path = _write(tmp_path, _catalog(caller_keys={"java-backend": "absent"}))

        with pytest.raises(RuntimeError):
            load_catalog(path)

    def test_repr_hides_key(self) -> None:
        """
        对象打印不包含密钥
        """
        entry = ApiKeyConfig(id="k1", key=SECRET, owner="owner-1")

        assert SECRET not in repr(entry)


class TestKeySelection:
    """
    密钥选择策略
    """

    def test_default_policy_prefers_default_key(self, tmp_path: Path) -> None:
        """
        default 策略优先默认密钥
        """
        provider = LlmConfigProvider(_write(tmp_path, _catalog(default_key="k2")))

        assert provider.resolve().key_id == "k2"  # type: ignore[union-attr]

    def test_default_policy_uses_first_key_without_default(self, tmp_path: Path) -> None:
        """
        未指定默认密钥时使用第一把
        """
        provider = LlmConfigProvider(_write(tmp_path, _catalog(default_key=None)))

        assert provider.resolve().key_id == "k1"  # type: ignore[union-attr]

    def test_round_robin_rotates(self, tmp_path: Path) -> None:
        """
        round_robin 按顺序轮询
        """
        provider = LlmConfigProvider(_write(tmp_path, _catalog(selection="round_robin")))

        assert [provider.resolve().key_id for _ in range(3)] == ["k1", "k2", "k1"]  # type: ignore[union-attr]

    def test_caller_policy_uses_mapping_and_falls_back(self, tmp_path: Path) -> None:
        """
        caller 策略命中映射，未命中回落默认密钥
        """
        provider = LlmConfigProvider(_write(tmp_path, _catalog(selection="caller", caller_keys={"java-backend": "k2"})))

        assert provider.resolve("java-backend").key_id == "k2"  # type: ignore[union-attr]
        assert provider.resolve("unknown").key_id == "k1"  # type: ignore[union-attr]
        assert provider.resolve().key_id == "k1"  # type: ignore[union-attr]


class TestSettingsAndRequestBuilder:
    """
    配置开关与请求构造
    """

    def test_llm_enabled_when_catalog_exists(self, tmp_path: Path) -> None:
        """
        存在结构化配置即可启用
        """
        path = _write(tmp_path, _catalog())

        settings = Settings(
            _env_file=None,
            LLM_ENABLED=True,
            LLM_CONFIG_FILE=str(path),
            LLM_BASE_URL="",
            LLM_MODEL="",
            LLM_MOCK=False,
        )

        assert settings.has_structured_llm_config is True
        assert settings.llm_enabled is True

    def test_missing_catalog_and_legacy_fields_raises(self, tmp_path: Path) -> None:
        """
        既无配置也无旧版字段时报错
        """
        with pytest.raises(ValueError):
            Settings(
                _env_file=None,
                LLM_ENABLED=True,
                LLM_CONFIG_FILE=str(tmp_path / "absent.json"),
                LLM_BASE_URL="",
                LLM_MODEL="",
                LLM_MOCK=False,
            )

    def test_builder_uses_catalog(self, tmp_path: Path) -> None:
        """
        提供配置时请求取自配置文件
        """
        path = _write(tmp_path, _catalog())
        settings = Settings(_env_file=None, LLM_ENABLED=True, LLM_CONFIG_FILE=str(path), LLM_MOCK=False)

        request = LLMRequestBuilder(settings, LlmConfigProvider(path)).build("hi")

        assert request.url == "https://api-inference.modelscope.cn/v1/chat/completions"
        assert request.body["model"] == "Qwen/Qwen3.8-27B"
        assert request.headers["Authorization"] == f"Bearer {SECRET}"

    def test_builder_falls_back_to_legacy_settings(self) -> None:
        """
        未提供配置时沿用旧版单密钥写法
        """
        settings = Settings(
            _env_file=None,
            LLM_ENABLED=True,
            LLM_BASE_URL="https://legacy.test/v1",
            LLM_MODEL="legacy-model",
            LLM_API_KEY="legacy-key",
            LLM_MOCK=False,
        )

        request = LLMRequestBuilder(settings).build("hi")

        assert request.url == "https://legacy.test/v1/chat/completions"
        assert request.body["model"] == "legacy-model"
        assert request.headers["Authorization"] == "Bearer legacy-key"
