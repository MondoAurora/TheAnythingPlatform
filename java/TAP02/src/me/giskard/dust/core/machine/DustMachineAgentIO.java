package me.giskard.dust.core.machine;

import java.io.FileOutputStream;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import gen.boot.DustGenBootConsts;
import me.giskard.dust.api.Dust;
import me.giskard.dust.api.DustException;
import me.giskard.dust.api.DustHandle;
import me.giskard.dust.core.utils.DustUtils;
import me.giskard.dust.core.utils.DustUtilsConsts;
import me.giskard.dust.core.utils.DustUtilsJsonApi;

//@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustMachineAgentIO extends DustMachineAgent.MachineComponent
		implements DustGenBootConsts, DustUtilsConsts, DustMachineConsts {

	static DustMachineHandle hAspUnit;
	static DustMachineHandle hAspAsp;

	static DustMachineHandle hAttUnitHandles;
	static DustMachineHandle hAttUnitObjects;
	static DustMachineHandle hAttUnitState;

	static DustMachineHandle hTagStateInSync;

	DustMachineAgentCtx mcCtx;

	DustMachineAgentIO(DustMachineAgent machine) {
		super(machine);
		mcCtx = machine.mcCtx;
		
		hAspUnit = DustMachineBoot.getTokenHandle(TOKEN_MIND_ASP_UNIT);
		hAspAsp = DustMachineBoot.getTokenHandle(TOKEN_MIND_ASP_ASPECT);

		hAttUnitHandles = DustMachineBoot.getTokenHandle(TOKEN_DUST_ATT_UNIT_HANDLES);
		hAttUnitObjects = DustMachineBoot.getTokenHandle(TOKEN_DUST_ATT_UNIT_OBJECTS);
		hAttUnitState = DustMachineBoot.getTokenHandle(TOKEN_MIND_ATT_UNIT_STATE);

		hTagStateInSync = DustMachineBoot.getTokenHandle(TOKEN_MISC_TAG_STATE_IN_SYNC);

	}

	synchronized DustMachineHandle getUnit(String unitId, boolean createIfMissing) {
		DustMachineIdea iApp = mcCtx.getAppCtx();

		if (null == iApp) {
			Dust.log(null, "Should not be here");
		}

		DustMachineHandle hUnit = getHandleInt(iApp, hAspUnit, unitId, createIfMissing);

		return hUnit;
	}

	Collection<DustHandle> getUnits() {
		DustMachineIdea iApp = mcCtx.getAppCtx();

		Map<DustMachineHandle, DustMachineIdea> unitMap = DustUtils.simpleGet(iApp.content, hAttUnitObjects);

		return new TreeSet<DustHandle>(unitMap.keySet());
	}

	boolean inSync = false;

	protected boolean syncUnits(boolean load) throws Exception {
		boolean ret = false;

		DustMachineIdea iApp = mcCtx.getAppCtx();

		Map<DustMachineHandle, DustMachineIdea> unitMap = DustUtils.simpleGet(iApp.content, hAttUnitObjects);
		DustHandle hMsg = machine.access(DustAccess.Peek, null, iApp, HANDLE_DUST_ATT_NODE, HANDLE_STREAM_ATT_UNIT_HANDLER);

		if (load) {
			if (!inSync) {
				try {
					inSync = true;
					for (boolean chg = true; chg;) {
						chg = false;
						for (Map.Entry<DustMachineHandle, DustMachineIdea> eu : unitMap.entrySet()) {
							DustMachineIdea iUnit = eu.getValue();
							DustMachineHandle hUnit = eu.getKey();

							if (hTagStateInSync != iUnit.content.get(hAttUnitState)) {
								try {
									Dust.log(null, "Loading unit", iUnit);

									machine.access(DustAccess.Set, hUnit, hMsg, HANDLE_MISC_ATT_TARGET);

									machine.access(DustAccess.Set, HANDLE_MISC_TAG_CMD_LOAD, hMsg, HANDLE_MIND_ATT_CMD);
									machine.access(DustAccess.Commit, null, hMsg);

									iUnit.content.put(hAttUnitState, hTagStateInSync);
								} finally {
									machine.access(DustAccess.Delete, null, hMsg, HANDLE_MIND_ATT_CMD);
									machine.access(DustAccess.Delete, null, hMsg, HANDLE_MISC_ATT_TARGET);
								}

								chg = true;
								ret = true;

								break;
							}
						}
					}

					if (ret) {

						afterSyncUnits();

						Set<DustMachineHandle> uhs = new TreeSet<DustMachineHandle>(unitMap.keySet());
						for (DustMachineHandle hUnit : uhs) {
							DustMachineIdea iUnit = unitMap.get(hUnit);

							Map<DustMachineHandle, DustMachineIdea> ideaMap = DustUtils.simpleGet(iUnit.content, hAttUnitObjects);
							Map<String, DustMachineHandle> handleMap = DustUtils.simpleGet(iUnit.content, hAttUnitHandles);
							Dust.log(null, "boot", "unchanged", hUnit, handleMap.size(), ideaMap.size());

							for (Map.Entry<String, DustMachineHandle> ehm : handleMap.entrySet()) {
								DustMachineHandle h = ehm.getValue();

								if (null == h.type) {
									Dust.log(null, "no type for", ehm.getKey());
								}
								if (!ideaMap.containsKey(h)) {
									Dust.log(null, "no idea for", ehm.getKey());
								}
							}
						}
					}
				} finally {
					inSync = false;
				}
			}
		} else {
			for (Map.Entry<DustMachineHandle, DustMachineIdea> eu : unitMap.entrySet()) {
				DustMachineIdea iUnit = eu.getValue();
				DustMachineHandle hUnit = eu.getKey();

//				if (hTagStateInSync != iUnit.content.get(hAttUnitState)) 
				{

					saveUnit(hUnit, iUnit);

					ret = true;

//					break;
				}
			}

		}

		return ret;
	}

	public void saveUnit(DustMachineHandle handle, DustMachineIdea idea) throws Exception {

		if (handle.id.contains("sandbox")) {
			Dust.log(null, "test", "SKIP", handle);
			return;
		}

		Dust.log(null, "test", "======== saving unit", handle, "============");

		try (FileOutputStream fos = new FileOutputStream("localStore/" + handle.id + DUST_EXT_JSON)) {
			DustUtilsJsonApi.storeUnit(handle, fos);
		} catch (Throwable e) {
			DustException.wrap(e, "saving unit", handle.id);
		}
	}

	public synchronized DustHandle getHandle(String id, DustHandle type) {
		DustMachineHandle hUnit;
		boolean createIfMissing = (null != type);
		boolean onlyUnit = false;

		String[] ii = DustUtils.splitId(id);
		if (null != ii[0]) {
			hUnit = getUnit(ii[0], createIfMissing);
		} else {
			hUnit = getUnit(ii[1], createIfMissing);
			onlyUnit = true;
		}

		DustMachineIdea iUnit = mcCtx.resolveHandle(hUnit);

		if (machine.isRunning() && (hTagStateInSync != iUnit.content.get(hAttUnitState))) {
			try {
				syncUnits(true);
			} catch (Exception e) {
				DustException.wrap(e, "syncUnits failed after loading", hUnit);
			}
		}

		if (onlyUnit) {
			return hUnit;
		}

		if (DustHandle.PLACEHOLDER == type) {
			type = null;
		}

//		if (null == type) {
//			Dust.log(null, "getHandle", "null type", id);
//		}

		DustMachineHandle hType = (null == type) ? null
				: (type instanceof DustMachineHandle) ? (DustMachineHandle) type
						: getHandleInt(null, hAspAsp, type.getId(), true);

		DustMachineHandle hRet = getHandleInt(iUnit, hType, id, createIfMissing);

		return hRet;
	}

	DustMachineHandle getHandleInt(DustMachineIdea iUnit, DustMachineHandle type, String id, boolean createIfMissing) {
		if (null == iUnit) {
			String[] ii = DustUtils.splitId(id);
			if (null != ii[0]) {
				DustMachineHandle hUnit = getUnit(ii[0], createIfMissing);
				iUnit = mcCtx.resolveHandle(hUnit);
			}
		}

		DustMachineHandle hRet = (null == id) ? null : DustUtils.simpleGet(iUnit.content, hAttUnitHandles, id);

		if (null == hRet) {
			if (createIfMissing) {
				hRet = DustMachineBoot.getHandle(iUnit, type, id);
				Dust.log(null, "boot", "Handle created ", hRet);
			}
		} else {
			if ((null == hRet.type) && (null != type)) {
				hRet.type = type;
			}
		}

		return hRet;
	}

	public void afterSyncUnits() {
		DustHandle hPlatform = DustMachineBoot.getMachineData(TOKEN_DUST_ATT_PLATFORM);

		Collection<DustHandle> modules = machine.access(DustAccess.Get, null, null, HANDLE_DUST_ATT_CTX_APP,
				HANDLE_DUST_ATT_NODE, HANDLE_MISC_ATT_PARENT, HANDLE_DUST_ATT_MODULES);

		if (null == modules) {
			// QnD for thin client - boot units not downloaded yet
			return;
		}

		for (DustHandle mod : modules) {
			DustHandle mu = mod.getUnit();
			for (DustHandle h : DustMachineUtils.getUnitMembers(mu)) {
				if (HANDLE_DUST_ASP_IMPLEMENTATION.equals(h.getType())) {
					boolean match = machine.access(DustAccess.Check, hPlatform, h, HANDLE_DUST_ATT_PLATFORM);
					if (match) {
						DustHandle target = machine.access(DustAccess.Get, null, h, HANDLE_MISC_ATT_TARGET);
//						String cName = access(DustAccess.Get, null, h, HANDLE_MISC_ATT_KEY);
//						Dust.log(null, "Implementation found", target, cName);
						Dust.log(null, "Implementation found", target, h);
//						access(DustAccess.Set, cName, null, HANDLE_DUST_ATT_CTX_APP, HANDLE_DUST_ATT_BINARY_RESOLVER, target);
						machine.access(DustAccess.Set, h, null, HANDLE_DUST_ATT_CTX_APP, HANDLE_DUST_ATT_BINARY_RESOLVER, target);
					}
				}
			}
		}

//		Object rm = access(DustAccess.Get, Collections.EMPTY_MAP, null, HANDLE_DUST_ATT_CTX_APP,
//				HANDLE_DUST_ATT_BINARY_RESOLVER);
//
//		Dust.log(null, "Resolver map loaded", rm);

		if (!machine.isRunning()) {
			DustMachineIdea iApp = mcCtx.getAppCtx();

			Map<DustMachineHandle, DustMachineIdea> unitMap = DustUtils.simpleGet(iApp.content, hAttUnitObjects);

			for (DustMachineIdea iUnit : unitMap.values()) {
				machine.access(DustAccess.Insert, HANDLE_MISC_TAG_MANDATORY, iUnit.content, HANDLE_MIND_ATT_TAGS);
			}

			machine.access(DustAccess.Commit, null, null);

//			running = true;

			Collection<DustHandle> initAssemblies = machine.access(DustAccess.Get, Collections.EMPTY_LIST, null,
					HANDLE_DUST_ATT_CTX_APP, HANDLE_DUST_ATT_NODE, HANDLE_MISC_ATT_INIT);

			for (DustHandle assembly : initAssemblies) {
				machine.access(DustAccess.Set, assembly, null, HANDLE_DUST_ATT_CTX_DLG, HANDLE_DUST_ATT_ASSEMBLY);

				Collection<DustHandle> initMessages = machine.access(DustAccess.Get, Collections.EMPTY_LIST, assembly,
						HANDLE_MISC_ATT_INIT);
				for (DustHandle msg : initMessages) {
					machine.access(DustAccess.Commit, null, msg);
				}
			}
		}
	}
}
