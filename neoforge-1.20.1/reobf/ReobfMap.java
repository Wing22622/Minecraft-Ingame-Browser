import net.minecraftforge.srgutils.IMappingFile;

import java.nio.file.Path;

/**
 * Chains Mojang's official mappings (official name to obfuscated) with NeoForm's
 * obfuscated-to-runtime map (official class names, SRG members). The result renames
 * a dev jar onto the names NeoForge 1.20.1 actually runs.
 */
public final class ReobfMap {
	private ReobfMap() {
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 3) {
			throw new IllegalArgumentException("usage: ReobfMap <client.txt> <output.tsrg> <mojmap-to-srg.tsrg>");
		}
		IMappingFile officialToObf = IMappingFile.load(new java.io.File(args[0]));
		IMappingFile obfToRuntime = IMappingFile.load(new java.io.File(args[1]));
		IMappingFile officialToRuntime = officialToObf.chain(obfToRuntime);
		officialToRuntime.write(Path.of(args[2]), IMappingFile.Format.TSRG2, false);
	}
}
