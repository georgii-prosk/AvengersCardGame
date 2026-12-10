package com.avengers.cardgame.command.commands.disassemble;

/**
 * Данные сценария разбора карточек.
 *
 * @param page      текущая страница коллекции
 * @param heroId    выбранная карточка
 * @param quantity  выбранное количество
 * @param available доступное количество копий
 */
public record DisassembleData(
        int page,
        Long heroId,
        Integer quantity,
        int available
) {

    public DisassembleData withPage(int newPage) {
        return new DisassembleData(newPage, heroId, quantity, available);
    }

    public DisassembleData withHero(long newHeroId, int newAvailable) {
        return new DisassembleData(page, newHeroId, quantity, newAvailable);
    }

    public DisassembleData withQuantity(int newQuantity) {
        return new DisassembleData(page, heroId, newQuantity, available);
    }
}
