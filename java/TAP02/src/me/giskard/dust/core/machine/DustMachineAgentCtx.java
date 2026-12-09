package me.giskard.dust.core.machine;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;

import gen.boot.DustGenBootConsts;
import me.giskard.dust.api.DustException;
import me.giskard.dust.api.DustHandle;
import me.giskard.dust.core.utils.DustUtils;
import me.giskard.dust.core.utils.DustUtilsConsts;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustMachineAgentCtx extends DustMachineAgent.MachineComponent
		implements DustGenBootConsts, DustUtilsConsts, DustMachineConsts {

	DustMachineAgentCtx(DustMachineAgent machine) {
		super(machine);
	}

	WeakHashMap<Object, Map> THREAD_ANCHORS = new WeakHashMap<Object, Map>();

	ThreadLocal<DustMachineIdea> THREADS = new ThreadLocal<DustMachineIdea>() {
		public void set(DustMachineIdea value) {
			super.set(value);
		};
	};

//	static DustMachineIdea SINGLE_THREAD;

//	static boolean multiThread = false;

	DustMachineIdea accessThread(DustAccess access, DustMachineIdea iThread) {
		switch (access) {
		case Get:
//			return multiThread ? THREADS.get() : SINGLE_THREAD;
			return THREADS.get();
		case Set:
//			if (multiThread) {
			THREADS.set(iThread);
//			} else {
//				if (null == SINGLE_THREAD) {
//					SINGLE_THREAD = iThread;
//				}
//			}
			break;
		case Delete:
			THREADS.remove();
			break;
		default:
			DustException.wrap(null, "Should not be here!");
			break;
		}

		return iThread;
	}

	DustMachineIdea getAppCtx() {
		return getCtx(DustMachineAgent.hAttCtxApp);
	}

	DustMachineIdea getCtx(Object key) {
		DustMachineIdea it = accessThread(DustAccess.Get, null);
//		DustMachineIdea it = THREADS.get();
		DustMachineIdea iCtx = DustUtils.simpleGet(it.content, DustMachineAgent.hAttCallStack, 0);
		return (null == iCtx) ? null : (DustMachineIdea) iCtx.content.get(key);
	}

	protected synchronized void manageThread(DustThreadAction action, Object anchor) {
		DustMachineIdea iThread = accessThread(DustAccess.Get, null);
//		DustMachineIdea iThread = THREADS.get();
		Map anchored;

		switch (action) {
		case SetAnchor: {
			anchored = new TreeMap();
			Map src = ((DustMachineIdea) DustUtils.simpleGet(iThread.content, DustMachineAgent.hAttCallStack, 0)).content;

			anchored.put(HANDLE_DUST_ATT_CTX_APP, ((DustMachineIdea) src.get(HANDLE_DUST_ATT_CTX_APP)).mh);
			anchored.put(HANDLE_DUST_ATT_CTX_DLG, ((DustMachineIdea) src.get(HANDLE_DUST_ATT_CTX_DLG)).mh);
			anchored.put(HANDLE_DUST_ATT_CTX_AGT, ((DustMachineIdea) src.get(HANDLE_DUST_ATT_CTX_AGT)).mh);

			THREAD_ANCHORS.put(anchor, anchored);
		}
			break;
		case Connect: {
			anchored = THREAD_ANCHORS.get(anchor);
			if (null == iThread) {
				DustMachineHandle hThread = DustMachineBoot.getMachineHandle(TOKEN_DUST_ASP_THREAD);
				iThread = DustMachineBoot.getIdea(hThread);

				Set<DustMachineHandle> threads = DustMachineBoot.getMachineData(TOKEN_DUST_ATT_ALLTHREADS);
				threads.add(hThread);

				accessThread(DustAccess.Set, iThread);
//				THREADS.set(iThread);
			}

			DustMachineHandle hDlg = DustMachineBoot.getMachineHandle(TOKEN_DUST_ASP_DIALOG);
			Set<DustMachineHandle> dialogs = DustMachineBoot.getMachineData(TOKEN_DUST_ATT_ALLDIALOGS);
			dialogs.add(hDlg);

			DustMachineIdea iDlg = DustMachineBoot.getIdea(hDlg);

			DustMachineHandle hCtx = DustMachineBoot.getMachineHandle(TOKEN_DUST_ASP_CALL_CONTEXT);
			DustMachineIdea iCtx = DustMachineBoot.getIdea(hCtx);

			iCtx.content.put((DustMachineHandle) HANDLE_DUST_ATT_CTX_APP,
					DustMachineBoot.getIdea((DustMachineHandle) anchored.get(HANDLE_DUST_ATT_CTX_APP)));
			iCtx.content.put((DustMachineHandle) HANDLE_DUST_ATT_CTX_AGT,
					DustMachineBoot.getIdea((DustMachineHandle) anchored.get(HANDLE_DUST_ATT_CTX_AGT)));
			iCtx.content.put((DustMachineHandle) HANDLE_DUST_ATT_CTX_DLG, iDlg);

			ArrayList cs = DustUtils.safeGet(iThread.content, ARRAY_CREATOR, HANDLE_DUST_ATT_CALL_STACK);
			cs.clear();
			cs.add(iCtx);
			iThread.content.put((DustMachineHandle) HANDLE_DUST_ATT_DIALOG, hDlg);
		}
			break;
//		case ReleaseSuccess:
////			commitLocalObjects();
//			// NO break
//		case ReleaseFailure: {
//			DustMachineHandle hDlg = access(DustAccess.Delete, null, iThread, HANDLE_DUST_ATT_DIALOG);
//			access(DustAccess.Delete, hDlg, null);
//			access(DustAccess.Delete, iThread.mh, null);
//
//			Set<DustMachineHandle> threads = DustMachineBoot.getMachineData(TOKEN_DUST_ATT_ALLTHREADS);
//			threads.remove(iThread.mh);
//			Set<DustMachineHandle> dialogs = DustMachineBoot.getMachineData(TOKEN_DUST_ATT_ALLDIALOGS);
//			dialogs.remove(hDlg);
//
//			accessThread(DustAccess.Delete, iThread);
////			THREADS.remove();
//		}
//			break;
		}
	}

	DustMachineIdea resolveHandle(DustHandle h) {
		return machine.isRunning() ? resolveHandle(h, false) : DustMachineBoot.getIdea((DustMachineHandle) h);
	}

	static DustMachineIdea resolveHandle(DustHandle h, boolean change) {
		DustMachineHandle mh = (DustMachineHandle) h;

//		if (!running) {
		return DustMachineBoot.getIdea(mh);
//		}
//
//		Map<DustMachineHandle, DustMachineIdea> localIdeas = change
//				? DustUtils.safeGet(getCtx(HANDLE_DUST_ATT_CTX_DLG).content, SORTEDMAP_CREATOR, hAttUnitObjects)
//				: DustUtils.simpleGet(getCtx(HANDLE_DUST_ATT_CTX_DLG).content, hAttUnitObjects);
//		DustMachineIdea idea = (null == localIdeas) ? null : localIdeas.get(mh);
//
//		if (null == idea) {
//			idea = DustMachineBoot.getIdea(mh);
//
//			if (change && multiThread) {
//				DustMachineIdea copy = new DustMachineIdea(mh);
//				if (null != idea) {
//					DustMachineUtils.loadData(copy, idea);
//				}
//				localIdeas.put(mh, copy);
//
//				Dust.log(null, "*****  Local copy created for", mh);
//
//				idea = copy;
//			}
//		}
//
//		return idea;
	}
	
	public DustMachineIdea openContextOnCurrentThread(DustHandle hAgent, DustHandle hMessage) {
		DustMachineIdea iThread = accessThread(DustAccess.Get, null);
		
	// TODO this looks bad???

		DustMachineHandle hCtx = DustMachineBoot.getMachineHandle(TOKEN_DUST_ASP_CALL_CONTEXT);
		DustMachineIdea iCtx = resolveHandle(hCtx);

		iCtx.content.put((DustMachineHandle) HANDLE_DUST_ATT_CTX_APP, getCtx(HANDLE_DUST_ATT_CTX_APP));
		iCtx.content.put((DustMachineHandle) HANDLE_DUST_ATT_CTX_DLG, getCtx(HANDLE_DUST_ATT_CTX_DLG));
		iCtx.content.put((DustMachineHandle) HANDLE_DUST_ATT_CTX_AGT, resolveHandle((DustMachineHandle) hAgent));
		iCtx.content.put((DustMachineHandle) HANDLE_DUST_ATT_CTX_MSG, resolveHandle((DustMachineHandle) hMessage));

		machine.access(DustAccess.Insert, iCtx, iThread, HANDLE_DUST_ATT_CALL_STACK, 0);
		
		return iThread;
	}


//	public Object optResolveRef(Object curr) {
//		Object ret = curr;
//
//		if ((curr instanceof DustHandle)
//				&& (!machine.running || HANDLE_MIND_ASP_REFERENCE.equals(((DustHandle) curr).getType()))) {
//			DustMachineIdea iRef = resolveHandle((DustHandle) curr);
//			Collection trail = (Collection) iRef.content.get(HANDLE_MIND_ATT_TRAIL);
//
//			if (null != trail) {
//				Object target = iRef.content.get(HANDLE_MISC_ATT_TARGET);
//				ret = machine.access(DustAccess.Peek, null, target, trail.toArray());
//			}
//		}
//
//		return ret;
//	}

//	synchronized void commitLocalObjects() {
//		Map<DustMachineHandle, DustMachineIdea> localObjects = DustUtils.simpleGet(getCtx(HANDLE_DUST_ATT_CTX_DLG).content,
//				hAttUnitObjects);
//
//		if (null != localObjects) {
//			for (DustMachineIdea li : localObjects.values()) {
//				DustMachineIdea idea = DustMachineBoot.getIdea(li.mh);
//
//				// should later manage commit IDs and check current to detect collision.
//
//				idea.content.clear();
//				idea.content.putAll(li.content);
//			}
//		}
//	}

}
