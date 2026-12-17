package org.liziyowo.mineclash.unit;

/**
 * Clash 单位共享的能力接口。
 *
 * <p>外部代码（编辑器、血条、觉醒道具等）应依赖本接口而不是具体的
 * {@code ClashMob} 实现，这样以后即使某个单位不继承 {@code ClashMob}，
 * 只要实现了这套能力，也能直接复用这些功能。</p>
 */
public interface ClashUnit {

    int getLevel();

    void setLevel(int level);

    /** 等级带来的属性倍率；由模组统一的等级成长常数决定。 */
    double getLevelMultiplier();

    boolean evolvable();

    boolean evolved();

    void setEvolved(boolean evolved);

    boolean enableHeroic();

    boolean heroic();

    void setHeroic(boolean heroic);

    /** 被技能临时强化过的单位（例如勇者小皮卡的煎饼强化）。 */
    boolean boosted();

    void setBoosted(boolean boosted);

    /** 技能是否还可以发动。 */
    boolean canUseHeroSkill();

    void useHeroSkill();

    Rarity getRarity();

    /** 由稀有度决定的最低等级。 */
    default int getMinLevel() {
        Rarity rarity = getRarity();
        return (rarity == null ? Rarity.UNDEFINED : rarity).minimumLevel();
    }

    enum Rarity {
        UNDEFINED(1),
        COMMON(1),
        RARE(3),
        EPIC(6),
        LEGENDARY(9),
        HERO(11);

        private final int minimumLevel;

        Rarity(int minimumLevel) {
            this.minimumLevel = minimumLevel;
        }

        public int minimumLevel() {
            return minimumLevel;
        }
    }
}
