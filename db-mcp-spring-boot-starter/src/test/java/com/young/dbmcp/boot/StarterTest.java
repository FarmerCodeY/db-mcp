package com.young.dbmcp.boot;

import com.young.dbmcp.api.DatabaseMcp;
import com.young.dbmcp.provider.AssetProvider;
import com.young.dbmcp.security.AccessPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class StarterTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(DatabaseMcpAutoConfiguration.class));

    @Test void disabledByDefault() {
        runner.run(ctx -> assertThat(ctx).doesNotHaveBean(DatabaseMcp.class));
    }

    @Test void failsClosedWithoutPolicy() {
        runner.withPropertyValues("db-mcp.enabled=true").withBean(AssetProvider.class, () -> mock(AssetProvider.class))
                .run(ctx -> assertThat(ctx).hasFailed());
    }

    @Test void embeddedWithoutHttp() {
        runner.withPropertyValues("db-mcp.enabled=true").withBean(AssetProvider.class, () -> mock(AssetProvider.class))
                .withBean(AccessPolicy.class, () -> actor -> { if (actor == null) throw new SecurityException(); })
                .run(ctx -> {
                    assertThat(ctx).doesNotHaveBean("mcpTransport");
                    assertThat(ctx.getBean(DatabaseMcp.class).catalog(() -> "test")).hasSize(2);
                });
    }
}
