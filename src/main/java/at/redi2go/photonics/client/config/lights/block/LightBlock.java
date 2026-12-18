package at.redi2go.photonics.client.config.lights.block;

import at.redi2go.photonics.client.config.Variable;
import at.redi2go.photonics.client.config.lights.predicate.LightPredicate;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.util.List;

public interface LightBlock {
   Variable.Type<LightBlock> TYPE = new Variable.Type<>("light_block");

   List<LightPredicate> listPredicates() throws CommandSyntaxException;

   public static class Adapter extends TypeAdapter<LightBlock> {
      public static String PRIORITY_NAME = "priority";
      public static String VALUE_NAME = "value";

      // $VF: Inserted dummy exception handlers to handle obfuscated exceptions
      public void write(JsonWriter out, LightBlock lightBlock) throws IOException {
         Throwable var16;
         label40:
         if (lightBlock instanceof DefaultLightBlock var3) {
            DefaultLightBlock var10000 = var3;

            try {
               var17 = var10000.value();
            } catch (Throwable var10) {
               var16 = var10;
               boolean var10001 = false;
               break label40;
            }

            String var8 = var17;
            out.value(var8);
            return;
         } else {
            label53: {
               if (lightBlock instanceof LightBlockWithPriority var5) {
                  LightBlockWithPriority var18 = var5;

                  try {
                     var19 = var18.value();
                  } catch (Throwable var12) {
                     var16 = var12;
                     boolean var22 = false;
                     break label53;
                  }

                  String var14 = var19;
                  LightBlockWithPriority var20 = var5;

                  try {
                     var21 = var20.priority();
                  } catch (Throwable var11) {
                     var16 = var11;
                     boolean var23 = false;
                     break label53;
                  }

                  int var15 = var21;
                  if (true) {
                     out.beginObject();
                     out.name(PRIORITY_NAME);
                     out.value((long)var15);
                     out.name(VALUE_NAME);
                     out.value(var14);
                     out.endObject();
                     return;
                  }
               }

               out.nullValue();
               return;
            }
         }

         Throwable var13 = var16;
         throw new MatchException(var13.toString(), var13);
      }

      public LightBlock read(JsonReader in) throws IOException {
         switch (in.peek()) {
            case STRING:
               String str = in.nextString();
               if (!str.isEmpty() && str.charAt(0) == '*') {
                  return new LightBlockVariable(str.substring(1), Integer.MIN_VALUE);
               }

               return new DefaultLightBlock(str);
            case BEGIN_OBJECT:
               in.beginObject();
               String value = null;
               int priority = Integer.MIN_VALUE;

               while (in.hasNext() && in.peek() != JsonToken.END_OBJECT) {
                  String name = in.nextName();
                  switch (name) {
                     case "priority":
                        priority = in.nextInt();
                        break;
                     case "value":
                        value = in.nextString();
                        break;
                     default:
                        throw new IOException("unexpected name '" + name + "'");
                  }
               }

               in.endObject();
               if (value == null) {
                  throw new IOException("missing value for block");
               } else {
                  return (LightBlock)(!value.isEmpty() && value.charAt(0) == '*'
                     ? new LightBlockVariable(value.substring(1), priority)
                     : new LightBlockWithPriority(value, priority));
               }
            default:
               throw new IOException("unexpected token " + in.peek());
         }
      }
   }
}
