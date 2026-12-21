package dev.chickensplash.bookrooms.mixin.client;

import dev.chickensplash.bookrooms.Content;
import dev.chickensplash.bookrooms.client.BooksScreen;
import dev.chickensplash.bookrooms.book.BooksMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The book staff's menu screen, in the game's own registry of menu screens (keyed by the menu type's id), on every loader. */
@Mixin(MenuScreens.class)
abstract class MenuScreensMixin {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void bookrooms$books(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> registry, CallbackInfo ci) {
        MenuScreens.ScreenConstructor<BooksMenu, BooksScreen> books = BooksScreen::new;
        Registry.register(registry, Content.BOOKS_MENU, books);
    }
}
