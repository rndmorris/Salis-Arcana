package dev.rndmorris.salisarcana.core.asm.transformers;

import java.io.FileNotFoundException;
import java.io.PrintWriter;

import net.minecraft.entity.item.EntityItem;

import org.spongepowered.asm.lib.ClassVisitor;
import org.spongepowered.asm.lib.Label;
import org.spongepowered.asm.lib.MethodVisitor;
import org.spongepowered.asm.lib.Opcodes;
import org.spongepowered.asm.lib.util.TraceClassVisitor;

import dev.rndmorris.salisarcana.core.SalisArcanaCore;
import dev.rndmorris.salisarcana.core.asm.ClassTransformer;
import thaumcraft.common.tiles.TileCrucible;

/**
 * Replaces the {@code return} within {@link TileCrucible#attemptSmelt(EntityItem)}'s processing loop with a
 * {@code break}, making sure that partial processing of a stack still takes effect.
 */
public class CrucibleSmeltBreakInjector implements ClassTransformer {

    @Override
    public ClassVisitor transform(ClassVisitor output) {
        PrintWriter pw;
        try {
            pw = new PrintWriter("temp-log-tilecrucible.txt");
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }

        return new TraceClassVisitor(new CVisitor(output), pw);
    }

    private static class CVisitor extends ClassVisitor {

        public CVisitor(ClassVisitor classVisitor) {
            super(Opcodes.ASM9, classVisitor);
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
            String[] exceptions) {
            final MethodVisitor nextVisitor = super.visitMethod(access, name, descriptor, signature, exceptions);

            if ("attemptSmelt".equals(name) && "(Lnet/minecraft/entity/item/EntityItem;)V".equals(descriptor)) {
                return new MVisitor(nextVisitor);
            }

            return nextVisitor;
        }
    }

    private static class MVisitor extends MethodVisitor {

        private final Label breakLabel = new Label();

        /**
         * We're searching for a specific sequence of opcodes to find the "jump to the end of the loop" instruction.
         * <br />
         * Specifically:
         *
         * <pre>
         *     // within the loop
         *     1: INVOKEVIRTUAL net/minecraft/world/World.playSoundAtEntity(Lnet/minecraft/entity/Entity;Ljava/lang/String;FF)V
         *     4: RETURN --> replace with GOTO "break"
         *     // ...
         *     //    this.counter = -150L;
         *     5: LDC -150L
         *     6: PUTFIELD thaumcraft/common/tiles/TileCrucible.counter : J
         *     // a++ in the for() loop
         *     7: IINC [a] 1
         *    -4: GOTO [continue]
         *     <--- Insert "break" label here.
         * </pre>
         *
         * We need to jump immediately after this sequence in order to break out of the loop.
         */
        private int loopSeqNum = 0;

        protected MVisitor(MethodVisitor methodVisitor) {
            super(Opcodes.ASM9, methodVisitor);
        }

        @Override
        public void visitInsn(int opcode) {
            if (loopSeqNum == 1 && opcode == Opcodes.RETURN) {
                super.visitJumpInsn(Opcodes.GOTO, breakLabel);
                loopSeqNum = 4;
            } else {
                super.visitInsn(opcode);
                reset();
            }
        }

        @Override
        public void visitLdcInsn(Object value) {
            super.visitLdcInsn(value);
            if (loopSeqNum == 4 && value instanceof Long l && l == -150L) {
                loopSeqNum = 5;
            } else {
                reset();
            }
        }

        @Override
        public void visitIntInsn(int opcode, int operand) {
            super.visitIntInsn(opcode, operand);
            reset();
        }

        @Override
        public void visitVarInsn(int opcode, int varIndex) {
            super.visitVarInsn(opcode, varIndex);
            reset();
        }

        @Override
        public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
            super.visitFieldInsn(opcode, owner, name, descriptor);

            if (loopSeqNum == 5 && "thaumcraft/common/tiles/TileCrucible".equals(owner)
                && "counter".equals(name)
                && "J".equals(descriptor)) {
                loopSeqNum = 6;
            } else {
                reset();
            }
        }

        @Override
        public void visitTypeInsn(int opcode, String type) {
            super.visitTypeInsn(opcode, type);
            reset();
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);

            if (loopSeqNum == 0 && "net/minecraft/world/World".equals(owner)
                && "(Lnet/minecraft/entity/Entity;Ljava/lang/String;FF)V".equals(descriptor)
                && (SalisArcanaCore.isObf() ? "func_72956_a" : "playSoundAtEntity").equals(name)) {
                loopSeqNum = 1;
            } else {
                reset();
            }
        }

        @Override
        public void visitIincInsn(int varIndex, int increment) {
            super.visitIincInsn(varIndex, increment);
            if (loopSeqNum == 6 && increment == 1) {
                loopSeqNum = 7;
            } else {
                reset();
            }
        }

        @Override
        public void visitJumpInsn(int opcode, Label label) {
            super.visitJumpInsn(opcode, label);

            if (loopSeqNum == 7 && opcode == Opcodes.GOTO) {
                // Inject our "break-out" label.
                super.visitLabel(breakLabel);
                loopSeqNum = -4;
            } else {
                reset();
            }
        }

        private void reset() {
            // Reset to the last "checkpoint" in the sequence
            // 0, 1 -> 0
            // 4, 5, 6, 7 -> 4
            // -4 -> -4
            loopSeqNum &= ~3;
        }
    }
}
