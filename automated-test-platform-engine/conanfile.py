"""
AutomatedTestPlatform C 引擎依赖管理

使用 Conan 2.x 管理第三方依赖。
"""

from conan import ConanFile
from conan.tools.cmake import CMake, CMakeDeps, CMakeToolchain


class AutomatedTestPlatformEngineConan(ConanFile):
    """
    AutomatedTestPlatform C 引擎依赖管理
    """

    name = "automated-test-platform-engine"
    version = "0.1.0"
    license = "Apache-2.0"
    author = "ByDWL"
    description = "自动化测试平台 - C 计算引擎"

    # ==================== 二进制配置 ====================
    settings = "os", "compiler", "build_type", "arch"
    options = {"shared": [True, False], "fPIC": [True, False]}
    default_options = {
        "shared": False,
        "fPIC": True,
        # gRPC/Protobuf 静态链接
        "grpc/*:shared": False,
        "protobuf/*:shared": False,
    }

    # ==================== 依赖声明 ====================
    def requirements(self):
        # gRPC 1.69.0
        self.requires("grpc/1.69.0")

        # zlib 版本对齐 ConanCenter 上 grpc/protobuf 预编译二进制所使用的 1.3.x
        # 若解析到 zlib/1.4 会导致 grpc/protobuf 无匹配二进制而回退源码构建
        self.requires("zlib/1.3.1", override=True)

        # libgit2 负责仓库克隆/抓取与差异计算（内置 xdiff）
        # 1.9.0 在 ConanCenter 不存在，实际可用最高版本为 1.9.1
        self.requires("libgit2/1.9.1")

        # 第一阶段依赖（后续阶段启用）：
        # self.requires("cjson/1.7.18")
        # self.requires("pcre2/10.44")

    # ==================== 布局 ====================
    def layout(self):
        # 与 CMakePresets.json 的 conan-release 预设保持一致
        self.folders.source = "."
        self.folders.build = "build/conan-release"
        self.folders.generators = f"{self.folders.build}/generators"

    # ==================== 生成器 ====================
    def generate(self):
        deps = CMakeDeps(self)
        deps.generate()
        tc = CMakeToolchain(self)
        # 与 CMakePresets.json 保持一致使用 Ninja；否则 Conan 默认生成 Visual Studio 预设
        # 并向 toolchain 写入 CMAKE_GENERATOR_PLATFORM，导致 Ninja 生成器报错
        tc.generator = "Ninja"
        # 关闭 Conan 生成的 CMakeUserPresets.json，避免其自动预设与本工程
        # CMakePresets.json 中的 conan-release 预设重名（Duplicate preset）
        tc.user_presets_path = None
        tc.generate()

    # ==================== 构建 ====================
    def build(self):
        cmake = CMake(self)
        cmake.configure()
        cmake.build()

    # ==================== 包定义 ====================
    def package(self):
        cmake = CMake(self)
        cmake.install()

    def package_info(self):
        self.cpp_info.libs = ["atp_engine_core"]

    # ==================== 配置选项 ====================
    def config_options(self):
        if self.settings.os == "Windows":
            del self.options.fPIC
