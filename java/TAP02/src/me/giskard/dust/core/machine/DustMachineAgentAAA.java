package me.giskard.dust.core.machine;

import gen.boot.DustGenBootConsts;
import me.giskard.dust.core.utils.DustUtilsConsts;

//@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustMachineAgentAAA extends DustMachineAgent.MachineComponent implements DustGenBootConsts, DustUtilsConsts, DustMachineConsts {

	DustMachineAgentAAA(DustMachineAgent machine) {
		super(machine);
	}

	public Object checkAccess(DustMachineIdea iAgt, DustAccess acess, DustMachineIdea iTarget, DustMachineHandle hAtt,
			Object lastKey, Object valPrev, Object valNew) {
		Object ret = valNew;

		if ((null != iTarget) && (null != hAtt)) {
//			boolean pass = true;

//			if (pass && DustUtils.isChange(acess)) {
//				iTarget.mh.unit.content.put(hAttUnitState, hTagStateInSync);
//			}
		}

		return ret;
	}

}
