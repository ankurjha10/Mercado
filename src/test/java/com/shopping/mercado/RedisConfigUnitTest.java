package com.shopping.mercado;

import com.shopping.mercado.config.RedisConfig;
import com.shopping.mercado.dto.admin.UserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.nio.ByteBuffer;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RedisConfigUnitTest {

    @Test
    void cacheManagerSerializesAndDeserializesJavaTimeDtos() {
        RedisConfig redisConfig = new RedisConfig();
        RedisConnectionFactory factory = mock(RedisConnectionFactory.class);
        RedisCacheManager cacheManager = redisConfig.cacheManager(factory);
        cacheManager.afterPropertiesSet();

        RedisCacheConfiguration config = cacheManager.getCacheConfigurations().get("products");
        assertThat(config).isNotNull();

        @SuppressWarnings("unchecked")
        RedisSerializationContext.SerializationPair<Object> valuePair =
                (RedisSerializationContext.SerializationPair<Object>) config.getValueSerializationPair();

        UserResponse dto = UserResponse.builder()
                .userId(UUID.randomUUID())
                .name("Alice")
                .username("alice")
                .email("alice@example.com")
                .phoneNumber("1234567890")
                .role("CUSTOMER")
                .isActive(true)
                .createdAt(LocalDateTime.of(2026, 12, 4, 23, 0))
                .build();

        ByteBuffer bytes = valuePair.write(dto);
        Object restored = valuePair.read(bytes);

        assertThat(restored).isInstanceOf(UserResponse.class);
        UserResponse restoredDto = (UserResponse) restored;
        assertThat(restoredDto.getUsername()).isEqualTo("alice");
        assertThat(restoredDto.getCreatedAt()).isEqualTo(dto.getCreatedAt());
        assertThat(redisConfig.errorHandler()).isNotNull();
    }
}
