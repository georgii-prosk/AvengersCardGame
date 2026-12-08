package com.avengers.cardgame.command.commands.deck;

/**
 * Данные сценария настройки колоды.
 *
 * @param slot выбранный слот; {@code 0} — слот ещё не выбран
 * @param page текущая страница доступных карточек
 */
public record DeckData(int slot, int page) {

    /**
     * @return данные для просмотра колоды
     */
    public static DeckData initial() {
        return new DeckData(0, 1);
    }

    /**
     * Выбирает слот и сбрасывает страницу.
     *
     * @param newSlot номер слота
     * @return обновлённые данные
     */
    public DeckData withSlot(int newSlot) {
        return new DeckData(newSlot, 1);
    }

    /**
     * Меняет страницу доступных карточек.
     *
     * @param newPage номер страницы
     * @return обновлённые данные
     */
    public DeckData withPage(int newPage) {
        return new DeckData(slot, newPage);
    }
}
