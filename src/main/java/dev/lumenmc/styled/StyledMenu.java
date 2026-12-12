package dev.lumenmc.styled;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * Vanilla chest window (no client mod needed) for /lumen nick and /lumen sidebar: change or remove your nickname, switch the sidebar.
 * Every click is cancelled and handled on the server.
 */
public final class StyledMenu extends ChestMenu {
    public static final int NICK = 11, RESET = 13, SIDEBAR = 15;

    private final ServerPlayer owner;

    private StyledMenu(int id, Inventory inv, Container c, ServerPlayer owner) {
        super(MenuType.GENERIC_9x3, id, inv, c, 3);
        this.owner = owner;
        fill();
    }

    /** The menu without opening it (tests drive clicks on it directly). */
    public static StyledMenu create(int id, Inventory inv, ServerPlayer p) {
        return new StyledMenu(id, inv, new SimpleContainer(27), p);
    }

    public static int open(ServerPlayer p) {
        SimpleContainer c = new SimpleContainer(27);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new StyledMenu(id, inv, c, p), Component.literal(Lang.tr(p.clientInformation().language(), "lumenstyled.menu.title"))));
        return 1;
    }

    private String t(String key, Object... args) {
        return Lang.tr(owner.clientInformation().language(), key, args);
    }

    private static Component plain(String text) {
        return Component.literal(text).withStyle(s -> s.withItalic(false));
    }

    private static ItemStack icon(Item item, String name, List<String> lore, boolean glint) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, plain(name));
        if (!lore.isEmpty()) s.set(DataComponents.LORE, new ItemLore(lore.stream().map(StyledMenu::plain).toList()));
        if (glint) s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return s;
    }

    private void fill() {
        Container c = getContainer();
        c.clearContent();
        if (Config.get().nick.enabled) {
            Component nick = Nicks.nickComponent(owner);
            c.setItem(NICK, icon(Items.NAME_TAG, t("lumenstyled.menu.nick"),
                    List.of(nick == null ? t("lumenstyled.menu.nick_none") : t("lumenstyled.menu.nick_current", nick.getString()), t("lumenstyled.menu.nick_hint")), nick != null));
            c.setItem(RESET, icon(Items.BARRIER, t("lumenstyled.menu.nick_reset"), List.of(), false));
        }
        if (Config.get().sidebar.enabled) {
            boolean on = Sidebar.wanted(owner);
            c.setItem(SIDEBAR, icon(on ? Items.EMERALD_BLOCK : Items.REDSTONE_BLOCK,
                    t(on ? "lumenstyled.menu.sidebar_on" : "lumenstyled.menu.sidebar_off"), List.of(t("lumenstyled.menu.sidebar_hint")), on));
        }
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (player == owner && slot >= 0 && slot < 27 && input == ContainerInput.PICKUP && !getContainer().getItem(slot).isEmpty()) {
            var src = owner.createCommandSourceStack();
            switch (slot) {
                case NICK -> {
                    // an item window cannot take text: close it and offer the command ready to type
                    owner.closeContainer();
                    owner.sendSystemMessage(Component.literal(t("lumenstyled.menu.nick_prompt")).withStyle(Style.EMPTY.withColor(0x55FF55)
                            .withClickEvent(new ClickEvent.SuggestCommand("/lumen nick "))));
                    return;
                }
                case RESET -> {
                    Nicks.reset(src.getServer(), owner);
                    owner.sendSystemMessage(Component.literal(t("lumenstyled.nick.reset")));
                }
                case SIDEBAR -> Commands.setSidebar(src, owner, !Sidebar.wanted(owner));
                default -> { }
            }
            fill();
        }
        broadcastFullState();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, net.minecraft.world.inventory.Slot slot) {
        return false;
    }
}
