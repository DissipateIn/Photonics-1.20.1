package at.redi2go.photonics.client.compat;

public final class SemVer {
   private final int[] components;

   public SemVer(int... var1) {
      this.components = var1;
   }

   public int getVersionComponentCount() {
      return this.components.length;
   }

   public int getVersionComponent(int var1) {
      return this.components[var1];
   }
}
