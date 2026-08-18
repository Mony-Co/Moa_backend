package com.moa.backend.personalfeed.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManagerFactory;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ErdJpaMappingIntegrationTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void registersEveryIndependentErdTableAsAnEntity() {
        Set<Class<?>> mappedEntityClasses = entityManagerFactory.getMetamodel()
                .getEntities()
                .stream()
                .map(entity -> (Class<?>) entity.getJavaType())
                .collect(Collectors.toSet());

        assertThat(mappedEntityClasses)
                .contains(
                        AppUserEntity.class,
                        FriendGroupEntity.class,
                        GroupMemberEntity.class,
                        PostEmotionEntity.class,
                        PostEntity.class,
                        TagEntity.class,
                        MainEmotionEntity.class,
                        ReactionEntity.class,
                        CommentEntity.class,
                        QuestionEntity.class,
                        QuestionAnswerEntity.class
                );
    }
}
