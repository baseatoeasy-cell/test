// Compile-time stub (signature only, from Mystical Agriculture 7.0.24): the real class comes with that mod; never packaged.
package com.blakebr0.mysticalagriculture.api;

import com.blakebr0.mysticalagriculture.api.registry.ICropRegistry;
import com.blakebr0.mysticalagriculture.api.registry.IMobSoulTypeRegistry;

public interface IMysticalAgriculturePlugin {
    default void onRegisterCrops(ICropRegistry registry) { }

    default void onPostRegisterCrops(ICropRegistry registry) { }

    default void onRegisterMobSoulTypes(IMobSoulTypeRegistry registry) { }
}
