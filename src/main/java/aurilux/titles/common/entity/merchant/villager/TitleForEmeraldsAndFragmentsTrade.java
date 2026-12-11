package aurilux.titles.common.entity.merchant.villager;

import aurilux.titles.common.init.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.Optional;

public record TitleForEmeraldsAndFragmentsTrade(Rarity titleRarity, int maxUses, int xpValue) implements VillagerTrades.ItemListing {
    @Override
    public MerchantOffer getOffer(Entity trader, RandomSource rand) {
        ItemCost firstInput;
        ItemCost secondInput;
        ItemStack output;
        switch (titleRarity) {
            case RARE:
                output = new ItemStack(ModItems.TITLE_SCROLL_RARE.get());
                firstInput = new ItemCost(Items.EMERALD, 8);
                secondInput = new ItemCost(ModItems.TITLE_FRAGMENT.get(), 4);
                break;
            case UNCOMMON:
                output = new ItemStack(ModItems.TITLE_SCROLL_UNCOMMON.get());
                firstInput = new ItemCost(Items.EMERALD, 4);
                secondInput = new ItemCost(ModItems.TITLE_FRAGMENT.get(), 2);
                break;
            default:
                output = new ItemStack(ModItems.TITLE_SCROLL_COMMON.get());
                firstInput = new ItemCost(Items.EMERALD, 2);
                secondInput = new ItemCost(ModItems.TITLE_FRAGMENT.get(), 1);
                break;
        }
        return new MerchantOffer(firstInput, Optional.of(secondInput), output, maxUses, xpValue, .2f);
    }
}