package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.client.BooksScreen;
import dev.chickensplash.bookrooms.book.BooksMenu;
import net.minecraft.client.gui.screens.MenuScreens;
//? if >1.21.1
import net.minecraft.core.Registry;
//? if >1.21.1
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The book staff's menu screen, in the game's own registry of menu screens (keyed by the menu type's id), on every loader. */
@Mixin(MenuScreens.class)
abstract class MenuScreensMixin {
    //? if >1.21.1 {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void bookrooms$books(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> registry, CallbackInfo ci) {
        MenuScreens.ScreenConstructor<BooksMenu, BooksScreen> books = BooksScreen::new;
        Registry.register(registry, Content.BOOKS_MENU, books);
    }
    //?} else {
    /*@org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private static java.util.Map<net.minecraft.world.inventory.MenuType<?>, MenuScreens.ScreenConstructor<?, ?>> SCREENS;

    // Before 1.21.2 they are kept by menu type: put in before a menu's screen is made (the Fabric jar opens up
    // ScreenConstructor, which the game keeps private; the other loaders make it public).
    @Inject(method = "create", at = @At("HEAD"))
    private static void bookrooms$books(CallbackInfo ci) {
        MenuScreens.ScreenConstructor<BooksMenu, BooksScreen> books = BooksScreen::new;
        SCREENS.putIfAbsent(Content.booksMenu(), books);
    }
    *///?}
}
