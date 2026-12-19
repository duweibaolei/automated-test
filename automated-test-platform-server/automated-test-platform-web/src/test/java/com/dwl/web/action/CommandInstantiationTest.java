package com.dwl.web.action;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.RegexPatternTypeFilter;

import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 命令类可实例化约束测试
 * <p>
 * 动作分发器与通用 CRUD 都用 Jackson 把请求体转成命令对象；Lombok 的 {@code @Builder}
 * 会覆盖默认无参构造，缺少无参构造时 Jackson 直接抛 InvalidDefinitionException，
 * 接口只会返回 400「动作参数格式错误」而拿不到任何业务错误。
 *
 * @Author ByDWL
 */
class CommandInstantiationTest {

    /**
     * 命令类命名与所在包
     */
    private static final Pattern COMMAND_CLASS = Pattern.compile(".*\\.application\\.command\\..*Command");

    /**
     * 全部命令类都应有可被 Jackson 使用的无参构造
     */
    @Test
    void everyCommandShouldBeInstantiableByJackson() {
        List<String> commandNames = scanCommands();

        assertThat(commandNames).as("未扫描到任何命令类，检查测试类路径").isNotEmpty();
        assertThat(commandNames.stream().filter(name -> !hasNoArgConstructor(name)).toList())
                .as("以下命令类缺少无参构造，对应接口只会返回 400")
                .isEmpty();
    }

    /**
     * 扫描服务层全部命令类
     *
     * @return 命令类全限定名
     */
    private List<String> scanCommands() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new RegexPatternTypeFilter(COMMAND_CLASS));
        return scanner.findCandidateComponents("com.dwl.service").stream()
                .map(BeanDefinition::getBeanClassName)
                .sorted()
                .toList();
    }

    /**
     * 判断类是否存在无参构造
     *
     * @param className 类全限定名
     * @return 存在返回 true
     */
    private boolean hasNoArgConstructor(String className) {
        try {
            Class.forName(className).getDeclaredConstructor();
            return true;
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            return false;
        }
    }
}
