package at.redi2go.photonics.client.magicavoxel;

import at.redi2go.photonics.client.rendering.schematics.Schematic;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

public class VoxReader {
   public static Schematic readToSchematic(InputStream inputStream) {
      MagicaVox.Chunk mainChunk = Objects.requireNonNull(readToVox(inputStream)).main;

      assert mainChunk != null;

      MagicaVox.Size size = (MagicaVox.Size)mainChunk.get(MagicaVox.Size.class).get(0).content;
      MagicaVox.Palette palette = (MagicaVox.Palette)mainChunk.get(MagicaVox.Palette.class).get(0).content;
      MagicaVox.Voxels voxels = (MagicaVox.Voxels)mainChunk.get(MagicaVox.Voxels.class).get(0).content;
      Schematic schematic = new Schematic(size.width, size.height, size.depth);

      for (int x = 0; x < size.width; x++) {
         for (int y = 0; y < size.height; y++) {
            for (int z = 0; z < size.depth; z++) {
               int paletteIndex = voxels.get(x, y, z);
               if (paletteIndex != 0) {
                  float[] color = MagicaVox.unpackNormalized(palette.get(paletteIndex));
                  color[3] = 0.5F - color[3] * 0.5F;
                  schematic.setEntry(x, y, z, MagicaVox.packNormalized(color));
               }
            }
         }
      }

      return schematic;
   }

   public static MagicaVox.Vox readToVox(InputStream inputStream) {
      InputBuffer buffer;
      try {
         buffer = new InputBuffer(MagicaVox.BYTE_ORDER, inputStream.readAllBytes());
      } catch (IOException var3) {
         throw new RuntimeException(var3);
      }

      if (!readString(buffer, 4).equals("VOX ")) {
         return null;
      } else {
         MagicaVox.Vox vox = new MagicaVox.Vox();
         vox.version = buffer.getInt();
         vox.main = readChunk(null, buffer);
         return vox;
      }
   }

   private static MagicaVox.Chunk readChunk(MagicaVox.Chunk root, InputBuffer buffer) {
      MagicaVox.Chunk chunk = new MagicaVox.Chunk();
      root = root != null ? root : chunk;
      chunk.id = readString(buffer, 4);
      int chunkContentSize = buffer.getInt();
      int chunkChildrenSize = buffer.getInt();
      InputBuffer contentBuffer = buffer.slice(chunkContentSize);
      InputBuffer childrenBuffer = buffer.slice(chunkChildrenSize);
      chunk.children = new HashMap<>();

      while (childrenBuffer.isAvailable()) {
         MagicaVox.Chunk childChunk = readChunk(root, childrenBuffer);
         if (childChunk.content != null) {
            chunk.children.computeIfAbsent(childChunk.content.getClass(), k -> new ArrayList<>()).add(childChunk);
         }
      }

      chunk.content = readContent(root, chunk.id, contentBuffer);
      return chunk;
   }

   private static Object readContent(MagicaVox.Chunk root, String id, InputBuffer buffer) {
      // $VF: Couldn't be decompiled
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      // java.lang.RuntimeException: invalid constant type: Ljava/lang/Object; with value MAIN
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.ConstExprent.toJava(ConstExprent.java:356)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.SwitchExprent.toJava(SwitchExprent.java:151)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.getCastedExprent(ExprProcessor.java:1018)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.ExitExprent.toJava(ExitExprent.java:86)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.listToJava(ExprProcessor.java:895)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.BasicBlockStatement.toJava(BasicBlockStatement.java:90)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.RootStatement.toJava(RootStatement.java:36)
      //   at org.jetbrains.java.decompiler.main.ClassWriter.writeMethod(ClassWriter.java:1283)
      //
      // Bytecode:
      // 000: aload 1
      // 001: astore 3
      // 002: bipush -1
      // 003: istore 4
      // 005: aload 3
      // 006: invokevirtual java/lang/String.hashCode ()I
      // 009: lookupswitch 293 12 2329422 213 2358713 107 2359052 229 2402290 279 2513204 152 2545665 122 2710000 137 3347863 182 3359085 197 3360354 167 3462653 262 3474213 245
      // 074: aload 3
      // 075: ldc "MAIN"
      // 077: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 07a: ifeq 12e
      // 07d: bipush 0
      // 07e: istore 4
      // 080: goto 12e
      // 083: aload 3
      // 084: ldc "SIZE"
      // 086: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 089: ifeq 12e
      // 08c: bipush 1
      // 08d: istore 4
      // 08f: goto 12e
      // 092: aload 3
      // 093: ldc "XYZI"
      // 095: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 098: ifeq 12e
      // 09b: bipush 2
      // 09c: istore 4
      // 09e: goto 12e
      // 0a1: aload 3
      // 0a2: ldc "RGBA"
      // 0a4: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 0a7: ifeq 12e
      // 0aa: bipush 3
      // 0ab: istore 4
      // 0ad: goto 12e
      // 0b0: aload 3
      // 0b1: ldc "nTRN"
      // 0b3: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 0b6: ifeq 12e
      // 0b9: bipush 4
      // 0ba: istore 4
      // 0bc: goto 12e
      // 0bf: aload 3
      // 0c0: ldc "nGRP"
      // 0c2: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 0c5: ifeq 12e
      // 0c8: bipush 5
      // 0c9: istore 4
      // 0cb: goto 12e
      // 0ce: aload 3
      // 0cf: ldc "nSHP"
      // 0d1: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 0d4: ifeq 12e
      // 0d7: bipush 6
      // 0d9: istore 4
      // 0db: goto 12e
      // 0de: aload 3
      // 0df: ldc "LAYR"
      // 0e1: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 0e4: ifeq 12e
      // 0e7: bipush 7
      // 0e9: istore 4
      // 0eb: goto 12e
      // 0ee: aload 3
      // 0ef: ldc "MATL"
      // 0f1: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 0f4: ifeq 12e
      // 0f7: bipush 8
      // 0f9: istore 4
      // 0fb: goto 12e
      // 0fe: aload 3
      // 0ff: ldc_w "rOBJ"
      // 102: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 105: ifeq 12e
      // 108: bipush 9
      // 10a: istore 4
      // 10c: goto 12e
      // 10f: aload 3
      // 110: ldc_w "rCAM"
      // 113: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 116: ifeq 12e
      // 119: bipush 10
      // 11b: istore 4
      // 11d: goto 12e
      // 120: aload 3
      // 121: ldc_w "NOTE"
      // 124: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
      // 127: ifeq 12e
      // 12a: bipush 11
      // 12c: istore 4
      // 12e: iload 4
      // 130: tableswitch 310 0 11 64 69 110 270 306 306 306 306 306 306 306 306
      // 170: ldc "MAIN"
      // 172: goto 26e
      // 175: new at/redi2go/photonics/client/magicavoxel/MagicaVox$Size
      // 178: dup
      // 179: invokespecial at/redi2go/photonics/client/magicavoxel/MagicaVox$Size.<init> ()V
      // 17c: astore 5
      // 17e: aload 5
      // 180: aload 2
      // 181: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.getInt ()I
      // 184: putfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Size.width I
      // 187: aload 5
      // 189: aload 2
      // 18a: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.getInt ()I
      // 18d: putfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Size.depth I
      // 190: aload 5
      // 192: aload 2
      // 193: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.getInt ()I
      // 196: putfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Size.height I
      // 199: aload 5
      // 19b: goto 26e
      // 19e: new at/redi2go/photonics/client/magicavoxel/MagicaVox$Voxels
      // 1a1: dup
      // 1a2: invokespecial at/redi2go/photonics/client/magicavoxel/MagicaVox$Voxels.<init> ()V
      // 1a5: astore 5
      // 1a7: aload 5
      // 1a9: aload 0
      // 1aa: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Chunk.children Ljava/util/Map;
      // 1ad: ldc at/redi2go/photonics/client/magicavoxel/MagicaVox$Size
      // 1af: invokeinterface java/util/Map.get (Ljava/lang/Object;)Ljava/lang/Object; 2
      // 1b4: checkcast java/util/List
      // 1b7: bipush 0
      // 1b8: invokeinterface java/util/List.get (I)Ljava/lang/Object; 2
      // 1bd: checkcast at/redi2go/photonics/client/magicavoxel/MagicaVox$Chunk
      // 1c0: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Chunk.content Ljava/lang/Object;
      // 1c3: checkcast at/redi2go/photonics/client/magicavoxel/MagicaVox$Size
      // 1c6: putfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Voxels.size Lat/redi2go/photonics/client/magicavoxel/MagicaVox$Size;
      // 1c9: aload 5
      // 1cb: aload 5
      // 1cd: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Voxels.size Lat/redi2go/photonics/client/magicavoxel/MagicaVox$Size;
      // 1d0: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Size.width I
      // 1d3: aload 5
      // 1d5: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Voxels.size Lat/redi2go/photonics/client/magicavoxel/MagicaVox$Size;
      // 1d8: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Size.height I
      // 1db: imul
      // 1dc: aload 5
      // 1de: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Voxels.size Lat/redi2go/photonics/client/magicavoxel/MagicaVox$Size;
      // 1e1: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Size.depth I
      // 1e4: imul
      // 1e5: newarray 8
      // 1e7: putfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Voxels.voxels [B
      // 1ea: aload 2
      // 1eb: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.getInt ()I
      // 1ee: istore 6
      // 1f0: bipush 0
      // 1f1: istore 7
      // 1f3: iload 7
      // 1f5: iload 6
      // 1f7: if_icmpge 22a
      // 1fa: aload 2
      // 1fb: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.get ()B
      // 1fe: istore 8
      // 200: aload 2
      // 201: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.get ()B
      // 204: istore 9
      // 206: aload 2
      // 207: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.get ()B
      // 20a: istore 10
      // 20c: aload 2
      // 20d: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.get ()B
      // 210: sipush 255
      // 213: iand
      // 214: i2b
      // 215: istore 11
      // 217: aload 5
      // 219: iload 8
      // 21b: iload 10
      // 21d: iload 9
      // 21f: iload 11
      // 221: invokevirtual at/redi2go/photonics/client/magicavoxel/MagicaVox$Voxels.set (IIII)V
      // 224: iinc 7 1
      // 227: goto 1f3
      // 22a: aload 2
      // 22b: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.isAvailable ()Z
      // 22e: ifeq 239
      // 231: new java/lang/IllegalStateException
      // 234: dup
      // 235: invokespecial java/lang/IllegalStateException.<init> ()V
      // 238: athrow
      // 239: aload 5
      // 23b: goto 26e
      // 23e: new at/redi2go/photonics/client/magicavoxel/MagicaVox$Palette
      // 241: dup
      // 242: invokespecial at/redi2go/photonics/client/magicavoxel/MagicaVox$Palette.<init> ()V
      // 245: astore 5
      // 247: aload 5
      // 249: aload 2
      // 24a: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.available ()I
      // 24d: bipush 2
      // 24e: ishr
      // 24f: newarray 10
      // 251: putfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Palette.colors [I
      // 254: aload 2
      // 255: aload 5
      // 257: getfield at/redi2go/photonics/client/magicavoxel/MagicaVox$Palette.colors [I
      // 25a: invokevirtual at/redi2go/photonics/client/magicavoxel/InputBuffer.getInt ([I)V
      // 25d: aload 5
      // 25f: goto 26e
      // 262: aconst_null
      // 263: goto 26e
      // 266: new java/lang/IllegalStateException
      // 269: dup
      // 26a: invokespecial java/lang/IllegalStateException.<init> ()V
      // 26d: athrow
      // 26e: areturn
   }

   private static String readString(InputBuffer buffer, int length) {
      byte[] content = new byte[length];

      for (int i = 0; i < content.length; i++) {
         content[i] = buffer.get();
      }

      return new String(content);
   }
}
