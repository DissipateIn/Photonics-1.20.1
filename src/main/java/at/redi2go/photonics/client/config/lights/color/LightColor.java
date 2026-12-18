package at.redi2go.photonics.client.config.lights.color;

import at.redi2go.photonics.client.config.Variable;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import org.joml.Vector3f;

public interface LightColor {
   Variable.Type<LightColor> TYPE = new Variable.Type<>("light_color");
   float SCALAR = 0.003921569F;

   int red();

   int blue();

   int green();

   default Vector3f toVec3f() {
      return new Vector3f((float)this.red() * 0.003921569F, (float)this.blue() * 0.003921569F, (float)this.green() * 0.003921569F);
   }

   int toOpaque();

   String toHex();

   public static class Adapter extends Variable.StrAdapter<LightColor, ColorVariable> {
      protected LightColor fromString(String str) throws IOException {
         if (str.startsWith("#")) {
            return RgbColor.fromHex(str);
         } else {
            try {
               return RgbColor.fromRgbString(str);
            } catch (CommandSyntaxException var3) {
               throw new IOException(var3.getMessage() + var3.getContext());
            }
         }
      }

      protected String toString(LightColor value) throws IOException {
         return value.toHex();
      }

      protected ColorVariable newVariable(String name) throws IOException {
         return new ColorVariable(name);
      }
   }
}
