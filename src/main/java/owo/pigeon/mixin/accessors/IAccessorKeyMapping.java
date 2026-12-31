package owo.pigeon.mixin.accessors;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface IAccessorKeyMapping {
    @Accessor("key")
    InputConstants.Key pigeon$getKey();

    @Accessor("clickCount")
    void pigeon$setClickCount(int clickCount);
}
