package com.avengers.cardgame.service.command;

/**
 * Имена команд бота.
 */
public final class CommandNames {

    /** Команда запуска бота. */
    public static final String START = "/start";

    /** Команда справки. */
    public static final String HELP = "/help";

    /** Команда профиля. */
    public static final String PROFILE = "/profile";

    /** Команда изменения имени. */
    public static final String SET_NAME = "/setname";

    /** Команда изменения описания. */
    public static final String SET_BIO = "/setbio";

    /** Команда ежедневной награды. */
    public static final String DAILY = "/daily";

    /** Команда инвентаря. */
    public static final String INVENTORY = "/inventory";

    /** Команда переключения страницы инвентаря. */
    public static final String INVENTORY_PAGE = "/inventory_page";

    /** Команда просмотра карточки. */
    public static final String VIEW_CARD = "/view_card";

    /** Команда разбора карточек. */
    public static final String DISASSEMBLE = "/disassemble";

    /** Команда переключения страницы разбора. */
    public static final String DISASSEMBLE_PAGE = "/disassemble_page";

    /** Команда выбора карточки для разбора. */
    public static final String DISASSEMBLE_PICK = "/disassemble_pick";

    /** Команда выбора количества карточек для разбора. */
    public static final String DISASSEMBLE_QTY = "/disassemble_qty";

    /** Команда подтверждения разбора. */
    public static final String DISASSEMBLE_CONFIRM = "/disassemble_confirm";

    /** Команда крафта. */
    public static final String CRAFT = "/craft";

    /** Команда крафта выбранной редкости. */
    public static final String CRAFT_MAKE = "/craft_make";

    /** Команда выставления лота на продажу. */
    public static final String SELL = "/sell";

    /** Команда переключения страницы продажи. */
    public static final String SELL_PAGE = "/sell_page";

    /** Команда выбора карточки для продажи. */
    public static final String SELL_PICK = "/sell_pick";

    /** Команда выбора цены лота. */
    public static final String SELL_PRICE = "/sell_price";

    /** Команда подтверждения лота. */
    public static final String SELL_CONFIRM = "/sell_confirm";

    /** Команда рынка. */
    public static final String MARKET = "/market";

    /** Команда переключения страницы рынка. */
    public static final String MARKET_PAGE = "/market_page";

    /** Команда фильтра рынка. */
    public static final String MARKET_FILTER = "/market_filter";

    /** Команда покупки лота. */
    public static final String MARKET_BUY = "/market_buy";

    /** Команда подтверждения покупки лота. */
    public static final String MARKET_BUY_CONFIRM = "/market_buy_confirm";

    /** Команда собственных лотов. */
    public static final String MARKET_MINE = "/market_mine";

    /** Команда снятия лота. */
    public static final String MARKET_CANCEL = "/market_cancel";

    /** Команда колоды. */
    public static final String DECK = "/deck";

    /** Команда открытия выбора карточки для слота колоды. */
    public static final String DECK_SLOT = "/deck_slot";

    /** Команда переключения страницы выбора карточки для колоды. */
    public static final String DECK_PAGE = "/deck_page";

    /** Команда выбора карточки для слота колоды. */
    public static final String DECK_PICK = "/deck_pick";

    /** Команда очистки слота колоды. */
    public static final String DECK_CLEAR = "/deck_clear";

    /** Команда боя. */
    public static final String BATTLE = "/battle";

    /** Команда открытия выбора уровня бота. */
    public static final String BATTLE_BOT = "/battle_bot";

    /** Команда выбора уровня бота. */
    public static final String BATTLE_BOT_LEVEL = "/battle_bot_level";

    /** Команда подтверждения боя с ботом. */
    public static final String BATTLE_BOT_CONFIRM = "/battle_bot_confirm";

    /** Команда боя со случайным соперником. */
    public static final String BATTLE_RANDOM = "/battle_random";

    /** Команда открытия списка соперников. */
    public static final String BATTLE_OPPONENTS = "/battle_opponents";

    /** Команда переключения страницы списка соперников. */
    public static final String BATTLE_OPPONENTS_PAGE = "/battle_opponents_page";

    /** Команда выбора соперника. */
    public static final String BATTLE_OPPONENT = "/battle_opponent";

    /** Команда рейтингового топа. */
    public static final String TOP = "/top";

    /** Команда активации промокода. */
    public static final String PROMO = "/promo";

    /** Команда открытия мастера создания промокода. */
    public static final String PROMO_CREATE = "/promo_create";

    /** Команда шага мастера промокода. */
    public static final String PROMO_NEW = "/promo_new";

    /** Команда списка промокодов. */
    public static final String PROMO_LIST = "/promo_list";

    /** Команда переключения страницы списка промокодов. */
    public static final String PROMO_LIST_PAGE = "/promo_list_page";

    /** Команда включения или отключения промокода. */
    public static final String PROMO_TOGGLE = "/promo_toggle";

    /** Команда отмены действия. */
    public static final String CANCEL = "/cancel";

    private CommandNames() {
    }
}
