package apap.ti._6.simbg_2106638173_be;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Tag("postgres")
@SpringBootTest(properties = {
		"spring.datasource.url=${POSTGRES_TEST_URL}",
		"spring.datasource.username=${POSTGRES_TEST_USERNAME}",
		"spring.datasource.password=${POSTGRES_TEST_PASSWORD}",
		"spring.datasource.hikari.connection-init-sql=SET lock_timeout = '10s'",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.properties.hibernate.default_schema=simbg5_test",
		"spring.jpa.properties.hibernate.hbm2ddl.create_namespaces=true",
		"spring.jpa.show-sql=false",
		"app.demo.seed-enabled=false",
		"ALLOWED_ORIGINS=http://localhost:5173",
		"JWT_SECRET=test-only-simbg5-signing-secret-32-bytes"
})
@interface PostgresTest {
}
