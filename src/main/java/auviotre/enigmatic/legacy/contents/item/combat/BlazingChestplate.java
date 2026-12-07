package auviotre.enigmatic.legacy.contents.item.combat;

import auviotre.enigmatic.legacy.api.item.IItemHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

public class BlazingChestplate extends Item {
    public BlazingChestplate() {
        // 26.1.2 port: Equipable and getEquipmentSlot/getEnchantmentValue/getDefaultAttributeModifiers are now components.
        super(IItemHelper.singleProperties().fireResistant().rarity(Rarity.RARE).enchantable(17)
                .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).build())
                .attributes(createAttributes()));
    }

    private static ItemAttributeModifiers createAttributes() {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        Identifier location = Identifier.withDefaultNamespace("armor.chestplate");
        builder.add(Attributes.ARMOR, new AttributeModifier(location, 5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST);
        builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(location, 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST);
        builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(location, 0.05, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST);
        builder.add(Attributes.BURNING_TIME, new AttributeModifier(location, -0.1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST);
        return builder.build();
    }
}
