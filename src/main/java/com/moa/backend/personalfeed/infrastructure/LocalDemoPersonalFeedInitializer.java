package com.moa.backend.personalfeed.infrastructure;

import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.TagEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.TagJpaRepository;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local")
public class LocalDemoPersonalFeedInitializer implements ApplicationRunner {
    private static final String DEMO_KAKAO_ID = "local-demo-user";
    private static final String DEMO_CONTENT_PREFIX = "[개발용]";

    private final AppUserJpaRepository appUserJpaRepository;
    private final PostEmotionJpaRepository postEmotionJpaRepository;
    private final PostJpaRepository postJpaRepository;
    private final TagJpaRepository tagJpaRepository;

    public LocalDemoPersonalFeedInitializer(
            AppUserJpaRepository appUserJpaRepository,
            PostEmotionJpaRepository postEmotionJpaRepository,
            PostJpaRepository postJpaRepository,
            TagJpaRepository tagJpaRepository
    ) {
        this.appUserJpaRepository = appUserJpaRepository;
        this.postEmotionJpaRepository = postEmotionJpaRepository;
        this.postJpaRepository = postJpaRepository;
        this.tagJpaRepository = tagJpaRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppUserEntity user = upsertDemoUser();
        Set<String> existingDemoContents = new HashSet<>(postJpaRepository
                .findByUserIdAndContentStartingWith(user.getId(), "[개발용]")
                .stream()
                .map(PostEntity::getContent)
                .toList());

        LocalDate today = LocalDate.now();
        insertDemoPost(
                user,
                existingDemoContents,
                "기쁨",
                DEMO_CONTENT_PREFIX + " 오랜만에 산책을 하며 햇살을 충분히 느꼈다. 가벼운 기분으로 하루를 시작한다.",
                today,
                9,
                List.of("산책", "일상")
        );
        insertDemoPost(
                user,
                existingDemoContents,
                "평온",
                DEMO_CONTENT_PREFIX + " 잠깐 쉬어가며 차 한 잔을 마셨다. 복잡했던 마음이 조금 정리됐다.",
                today,
                18,
                List.of("휴식", "마음")
        );
        insertDemoPost(
                user,
                existingDemoContents,
                "불안",
                DEMO_CONTENT_PREFIX + " 해야 할 일이 많아 잠시 마음이 조급했지만, 하나씩 정리하며 숨을 골랐다.",
                today.minusDays(1),
                10,
                List.of("마음정리", "일상")
        );
        insertDemoPost(
                user,
                existingDemoContents,
                "기쁨",
                DEMO_CONTENT_PREFIX + " 친구와 나눈 짧은 대화 덕분에 저녁까지 기분 좋게 웃을 수 있었다.",
                today.minusDays(1),
                20,
                List.of("친구", "행복")
        );
        insertDemoPost(
                user,
                existingDemoContents,
                "슬픔",
                DEMO_CONTENT_PREFIX + " 기대했던 일이 뜻대로 되지 않아 아쉬웠다. 오늘은 마음을 천천히 달래기로 했다.",
                today.minusDays(3),
                11,
                List.of("위로", "마음")
        );
        insertDemoPost(
                user,
                existingDemoContents,
                "슬픔",
                DEMO_CONTENT_PREFIX + " 하루 종일 집중한 탓에 지쳤지만, 따뜻한 샤워로 하루를 마무리했다.",
                today.minusDays(3),
                19,
                List.of("휴식", "하루마무리")
        );
        insertDemoPost(
                user,
                existingDemoContents,
                "화남",
                DEMO_CONTENT_PREFIX + " 예상치 못한 일정 변경에 당황했지만, 잠시 산책하며 마음을 가라앉혔다.",
                today.minusDays(5),
                15,
                List.of("산책", "감정정리")
        );
    }

    private AppUserEntity upsertDemoUser() {
        return appUserJpaRepository.findByKakaoId(DEMO_KAKAO_ID)
                .map(user -> {
                    user.updateDemoProfile("개발용 은정");
                    return user;
                })
                .orElseGet(() -> appUserJpaRepository.save(
                        AppUserEntity.createDemoUser(DEMO_KAKAO_ID, "개발용 은정")
                ));
    }

    private void insertDemoPost(
            AppUserEntity user,
            Set<String> existingDemoContents,
            String emotionCode,
            String content,
            LocalDate recordDate,
            int hour,
            List<String> tagNames
    ) {
        if (existingDemoContents.contains(content)) {
            postEmotionJpaRepository.findByPostUserIdAndPostContent(user.getId(), content)
                    .ifPresent(emotion -> emotion.changeEmotionName(emotionCode));
            return;
        }

        PostEntity post = insertPost(user, emotionCode, content, recordDate, hour);
        addTags(user, post, tagNames);
        existingDemoContents.add(content);
    }

    private PostEntity insertPost(
            AppUserEntity user,
            String emotionCode,
            String content,
            LocalDate recordDate,
            int hour
    ) {
        PostEntity post = postJpaRepository.save(PostEntity.createPersonal(
                user,
                content,
                recordDate.atTime(hour, 0).toInstant(ZoneOffset.UTC)
        ));
        postEmotionJpaRepository.save(PostEmotionEntity.create(post, emotionCode));
        return post;
    }

    private void addTags(AppUserEntity user, PostEntity post, List<String> tagNames) {
        for (String tagName : tagNames) {
            TagEntity tag = tagJpaRepository.findByUserIdAndContent(user.getId(), tagName)
                    .orElseGet(() -> tagJpaRepository.save(TagEntity.create(user, tagName)));
            post.addTag(tag);
        }
        postJpaRepository.save(post);
    }
}
