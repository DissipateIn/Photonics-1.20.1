package at.redi2go.photonics.client.mixin;

import at.redi2go.photonics.client.Raytracer;
import at.redi2go.photonics.client.api.AlphaMode;
import at.redi2go.photonics.client.api.LightingMode;
import at.redi2go.photonics.client.api.PhotonicsProperties;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.helpers.OptionalBoolean;
import net.irisshaders.iris.shaderpack.option.ShaderPackOptions;
import net.irisshaders.iris.shaderpack.properties.ShaderProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ShaderProperties.class},
   remap = false
)
public abstract class ShaderPropertiesMixin implements PhotonicsProperties {
   @Unique
   private OptionalBoolean isPhotonicsEnabled;
   @Unique
   private float renderScale;
   @Unique
   private int maxLights;
   @Unique
   private AlphaMode alphaMode;
   @Unique
   private float enchantmentGlintStrength;
   @Unique
   private OptionalBoolean useSeparateHandheldRays;
   @Unique
   private OptionalBoolean isGiEnabled;
   @Unique
   private OptionalBoolean isBlockLightEnabled;
   @Unique
   private OptionalBoolean isHandheldLightEnabled;
   @Unique
   private OptionalBoolean voxelizeLava;
   @Unique
   private OptionalBoolean enableLightBinning;
   @Unique
   private LightingMode lightingMode;
   @Unique
   private int restirInitialSamples;
   @Unique
   private int restirSpatialReuseSamples;
   @Unique
   private float restirSpatialReuseRadius;
   @Unique
   private int restirAccumulationFrames;
   @Unique
   private OptionalBoolean restirSoftShadows;
   @Unique
   private OptionalBoolean restirCombinedGi;
   @Unique
   private int denoiserPasses;
   @Unique
   private int maxSamples;

   @Unique
   private void photonics$resetDefaults() {
      this.isPhotonicsEnabled = OptionalBoolean.DEFAULT;
      this.renderScale = 1.0F;
      this.maxLights = 1000;
      this.alphaMode = PhotonicsProperties.DEFAULT_ALPHA_MODE;
      this.enchantmentGlintStrength = 0.2F;
      this.useSeparateHandheldRays = OptionalBoolean.DEFAULT;
      this.isGiEnabled = OptionalBoolean.DEFAULT;
      this.isBlockLightEnabled = OptionalBoolean.DEFAULT;
      this.isHandheldLightEnabled = OptionalBoolean.DEFAULT;
      this.enableLightBinning = OptionalBoolean.DEFAULT;
      this.voxelizeLava = OptionalBoolean.DEFAULT;
      this.lightingMode = PhotonicsProperties.DEFAULT_LIGHTING_MODE;
      this.restirInitialSamples = 32;
      this.restirSpatialReuseSamples = 5;
      this.restirSpatialReuseRadius = 10.0F;
      this.restirAccumulationFrames = 32;
      this.restirSoftShadows = OptionalBoolean.DEFAULT;
      this.restirCombinedGi = OptionalBoolean.DEFAULT;
      this.denoiserPasses = 5;
      this.maxSamples = 20;
   }

   @Inject(
      method = {"<init>()V"},
      at = {@At("TAIL")}
   )
   private void defaultInit(CallbackInfo ci) {
      this.photonics$resetDefaults();
   }

   @Inject(
      method = {"<init>(Ljava/lang/String;Lnet/irisshaders/iris/shaderpack/option/ShaderPackOptions;Ljava/lang/Iterable;)V"},
      at = {@At(value = "INVOKE", target = "Ljava/lang/Object;<init>()V", shift = At.Shift.AFTER)}
   )
   private void defaultInit2(String contents, ShaderPackOptions shaderPackOptions, Iterable environmentDefines, CallbackInfo ci) {
      this.photonics$resetDefaults();
   }

   /**
    * Fallback: after ShaderProperties finishes parsing, resolve any photonics.* keys whose values
    * are still option identifiers (e.g. PHOTONICS_ENABLED) using the active option map.
    * This covers Oculus builds where the synthetic lambda inject target does not match.
    */
   @Inject(
      method = {"<init>(Ljava/lang/String;Lnet/irisshaders/iris/shaderpack/option/ShaderPackOptions;Ljava/lang/Iterable;)V"},
      at = {@At("TAIL")}
   )
   private void resolvePhotonicsOptionsTail(String contents, ShaderPackOptions shaderPackOptions, Iterable environmentDefines, CallbackInfo ci) {
      if (contents == null) {
         return;
      }
      String[] lines = contents.split("\n");
      for (String rawLine : lines) {
         String line = rawLine.trim();
         if (line.isEmpty() || line.startsWith("#")) {
            continue;
         }
         int eq = line.indexOf('=');
         if (eq <= 0) {
            continue;
         }
         String key = line.substring(0, eq).trim();
         String value = line.substring(eq + 1).trim();
         if (!key.startsWith("photonics.")) {
            continue;
         }
         this.photonics$applyKeyValue(key, value);
      }

      // If the pack never set photonics.enabled to a concrete false, default to enabled.
      if (this.isPhotonicsEnabled == OptionalBoolean.DEFAULT) {
         this.isPhotonicsEnabled = OptionalBoolean.TRUE;
      }
   }

   @Inject(
      method = {"lambda$new$54"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/irisshaders/iris/shaderpack/properties/ShaderProperties;handleIntDirective(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/Consumer;)Z"
      )},
      require = 0
   )
   private void initFromProperties(CallbackInfo ci, @Local(name = {"key"}) String key, @Local(name = {"value"}) String value) {
      this.photonics$applyKeyValue(key, value);
   }

   @Unique
   private void photonics$applyKeyValue(String key, String value) {
      String resolved = photonics$resolveOptionValue(value);
      photonics$handleBoolean(key, resolved, "photonics.enabled", e -> this.isPhotonicsEnabled = e);
      photonics$handleFloat(key, resolved, "photonics.renderScale", e -> this.renderScale = e);
      photonics$handleNonZero(key, resolved, "photonics.maxLights", e -> this.maxLights = e);
      photonics$handleAlphaMode(key, resolved, "photonics.alphaMode", e -> this.alphaMode = e);
      photonics$handleFloat(key, resolved, "photonics.enchantmentGlintStrength", e -> this.enchantmentGlintStrength = e);
      photonics$handleBoolean(key, resolved, "photonics.useSeparateHandheldRays", e -> this.useSeparateHandheldRays = e);
      photonics$handleBoolean(key, resolved, "photonics.enableGi", e -> this.isGiEnabled = e);
      photonics$handleBoolean(key, resolved, "photonics.enableBlockLight", e -> this.isBlockLightEnabled = e);
      photonics$handleBoolean(key, resolved, "photonics.enableHandheldLight", e -> this.isHandheldLightEnabled = e);
      photonics$handleBoolean(key, resolved, "photonics.enableLightBinning", e -> this.enableLightBinning = e);
      photonics$handleBoolean(key, resolved, "photonics.voxelizeLava", e -> this.voxelizeLava = e);
      photonics$handleLightingMode(key, resolved, "photonics.lightingMode", e -> this.lightingMode = e);
      photonics$handleNonZero(key, resolved, "photonics.restirInitialSamples", e -> this.restirInitialSamples = e);
      photonics$handleNonZero(key, resolved, "photonics.restirSpatialReuseSamples", e -> this.restirSpatialReuseSamples = e);
      photonics$handleFloat(key, resolved, "photonics.restirSpatialReuseRadius", e -> this.restirSpatialReuseRadius = e);
      photonics$handleNonZero(key, resolved, "photonics.restirAccumulationFrames", e -> this.restirAccumulationFrames = e);
      photonics$handleUnsignedInt(key, resolved, "photonics.restirDenoiserPasses", e -> this.denoiserPasses = e);
      photonics$handleBoolean(key, resolved, "photonics.restirSoftShadows", e -> this.restirSoftShadows = e);
      photonics$handleBoolean(key, resolved, "photonics.restirCombinedGi", e -> this.restirCombinedGi = e);
      photonics$handleNonZero(key, resolved, "photonics.maxSamples", e -> this.maxSamples = e);
   }

   /**
    * Iris option identifiers (PHOTONICS_ENABLED, PHOTONICS_MAX_LIGHTS, ...) are written as the value
    * of photonics.* keys. Resolve them against the live changed-options map, then fall back to
    * known sensible defaults so raytracing still works when the option was never touched.
    */
   @Unique
   private static String photonics$resolveOptionValue(String value) {
      if (value == null || value.isEmpty()) {
         return value;
      }
      String trimmed = value.trim();
      Map<String, String> options = Raytracer.SHADERPACK_CHANGED_OPTIONS;
      if (options != null && options.containsKey(trimmed)) {
         return options.get(trimmed);
      }
      // Known Photonics option defaults when the user has not changed them
      return switch (trimmed) {
         case "PHOTONICS_ENABLED", "PHOTONICS_TWO_HANDHELD_RAYS", "PHOTONICS_RESTIR_SOFT_SHADOWS" -> "true";
         case "PHOTONICS_RESTIR_COMBINED_GI" -> "false";
         case "PHOTONICS_LIGHTING_MODE" -> "BASIC";
         case "PHOTONICS_ALPHA_MODE" -> "NONE";
         case "PHOTONICS_MAX_LIGHTS" -> "1000";
         case "PHOTONICS_MAX_SAMPLES" -> "20";
         case "PHOTONICS_GLINT_STRENGTH" -> "0.2";
         case "PHOTONICS_RESTIR_INITIAL_SAMPLES" -> "32";
         case "PHOTONICS_RESTIR_SPR_SAMPLES" -> "5";
         case "PHOTONICS_RESTIR_SPR_RADIUS" -> "10.0";
         case "PHOTONICS_RESTIR_ACCUMULATION" -> "32";
         case "PHOTONICS_RESTIR_DENOISER_PASSES" -> "5";
         default -> trimmed;
      };
   }

   @Unique
   private static boolean photonics$handleBoolean(String key, String value, String expectedKey, Consumer<OptionalBoolean> handler) {
      if (!expectedKey.equals(key)) {
         return false;
      }
      String lower = value.toLowerCase(Locale.ROOT);
      if ("true".equals(lower) || "1".equals(lower) || "on".equals(lower) || "yes".equals(lower)) {
         handler.accept(OptionalBoolean.TRUE);
      } else if ("false".equals(lower) || "0".equals(lower) || "off".equals(lower) || "no".equals(lower)) {
         handler.accept(OptionalBoolean.FALSE);
      } else {
         // Leave DEFAULT; caller may promote DEFAULT -> TRUE for photonics.enabled
         Iris.logger.debug("Photonics: could not parse boolean for " + key + " (value='" + value + "'), keeping default");
      }
      return true;
   }

   @Unique
   private static boolean photonics$handleNonZero(String key, String value, String expectedKey, Consumer<Integer> handler) {
      if (!expectedKey.equals(key)) {
         return false;
      }
      try {
         int result = Integer.parseInt(value.trim());
         if (result <= 0) {
            throw new NumberFormatException("Was less than or equal to 0");
         }
         handler.accept(result);
      } catch (NumberFormatException ex) {
         Iris.logger.debug("Photonics: unexpected integer for " + key + ": " + value);
      }
      return true;
   }

   @Unique
   private static boolean photonics$handleUnsignedInt(String key, String value, String expectedKey, Consumer<Integer> handler) {
      if (!expectedKey.equals(key)) {
         return false;
      }
      try {
         int result = Integer.parseInt(value.trim());
         if (result < 0) {
            throw new NumberFormatException("Was negative");
         }
         handler.accept(result);
      } catch (NumberFormatException ex) {
         Iris.logger.debug("Photonics: unexpected unsigned int for " + key + ": " + value);
      }
      return true;
   }

   @Unique
   private static boolean photonics$handleFloat(String key, String value, String expectedKey, Consumer<Float> handler) {
      if (!expectedKey.equals(key)) {
         return false;
      }
      try {
         handler.accept(Float.parseFloat(value.trim()));
      } catch (NumberFormatException ex) {
         Iris.logger.debug("Photonics: unexpected float for " + key + ": " + value);
      }
      return true;
   }

   @Unique
   private static boolean photonics$handleAlphaMode(String key, String value, String expectedKey, Consumer<AlphaMode> handler) {
      if (!expectedKey.equals(key)) {
         return false;
      }
      AlphaMode mode = photonics$parseAlphaMode(value);
      if (mode != null) {
         handler.accept(mode);
      } else {
         Iris.logger.debug("Photonics: unexpected alpha mode for " + key + ": " + value);
      }
      return true;
   }

   @Unique
   private static boolean photonics$handleLightingMode(String key, String value, String expectedKey, Consumer<LightingMode> handler) {
      if (!expectedKey.equals(key)) {
         return false;
      }
      LightingMode mode = photonics$parseLightingMode(value);
      if (mode != null) {
         handler.accept(mode);
      } else {
         Iris.logger.debug("Photonics: unexpected lighting mode for " + key + ": " + value);
      }
      return true;
   }

   @Unique
   private static AlphaMode photonics$parseAlphaMode(String value) {
      if (value == null) {
         return null;
      }
      String v = value.trim();
      try {
         return AlphaMode.valueOf(v.toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException ignored) {
      }
      try {
         int ordinal = Integer.parseInt(v);
         AlphaMode[] values = AlphaMode.values();
         if (ordinal >= 0 && ordinal < values.length) {
            return values[ordinal];
         }
      } catch (NumberFormatException ignored) {
      }
      return null;
   }

   @Unique
   private static LightingMode photonics$parseLightingMode(String value) {
      if (value == null) {
         return null;
      }
      String v = value.trim();
      try {
         return LightingMode.valueOf(v.toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException ignored) {
      }
      try {
         int ordinal = Integer.parseInt(v);
         LightingMode[] values = LightingMode.values();
         if (ordinal >= 0 && ordinal < values.length) {
            return values[ordinal];
         }
      } catch (NumberFormatException ignored) {
      }
      return null;
   }

   @Override
   public OptionalBoolean isPhotonicsEnabled() {
      return this.isPhotonicsEnabled;
   }

   @Override
   public float getRenderScale() {
      return this.renderScale;
   }

   @Override
   public int getMaxLights() {
      return this.maxLights;
   }

   @Override
   public AlphaMode getAlphaMode() {
      return this.alphaMode;
   }

   @Override
   public float getEnchantmentGlintStrength() {
      return this.enchantmentGlintStrength;
   }

   @Override
   public OptionalBoolean useSeparateHandheldRays() {
      return this.useSeparateHandheldRays;
   }

   @Override
   public OptionalBoolean isGiEnabled() {
      return this.isGiEnabled;
   }

   @Override
   public OptionalBoolean isBlockLightEnabled() {
      return this.isBlockLightEnabled;
   }

   @Override
   public OptionalBoolean isHandheldLightEnabled() {
      return this.isHandheldLightEnabled;
   }

   @Override
   public OptionalBoolean isLightBinningEnabled() {
      return this.enableLightBinning;
   }

   @Override
   public OptionalBoolean voxelizeLava() {
      return this.voxelizeLava;
   }

   @Override
   public LightingMode getLightingMode() {
      return this.lightingMode;
   }

   @Override
   public int getRestirInitialSamples() {
      return this.restirInitialSamples;
   }

   @Override
   public int getRestirSpatialReuseSamples() {
      return this.restirSpatialReuseSamples;
   }

   @Override
   public float getRestirSpatialReuseRadius() {
      return this.restirSpatialReuseRadius;
   }

   @Override
   public int getRestirAccumulationFrames() {
      return this.restirAccumulationFrames;
   }

   @Override
   public OptionalBoolean useRestirSoftShadows() {
      return this.restirSoftShadows;
   }

   @Override
   public OptionalBoolean useRestirCombinedGi() {
      return this.restirCombinedGi;
   }

   @Override
   public int getRestirDenoiserPasses() {
      return this.denoiserPasses;
   }

   @Override
   public int getMaxSamples() {
      return this.maxSamples;
   }

   @Shadow
   private static void handleBooleanDirective(String key, String value, String expectedKey, Consumer<OptionalBoolean> handler) {
      throw new AssertionError();
   }
}
