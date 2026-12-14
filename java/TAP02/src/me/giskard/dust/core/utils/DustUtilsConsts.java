package me.giskard.dust.core.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import gen.handles.giskard_me.DustGenHandles_mind_1;
import gen.handles.giskard_me.DustGenHandles_misc_1;
import me.giskard.dust.api.DustConsts;
import me.giskard.dust.api.DustException;
import me.giskard.dust.api.DustHandle;

@SuppressWarnings({"rawtypes", "unchecked"})
public interface DustUtilsConsts extends DustConsts, DustGenHandles_misc_1, DustGenHandles_mind_1 {
	
	enum DustCollType {
		One, Set, Arr, Map;
	};

	enum DustValType {
		Handle, Integer, Real, String, Bool, Raw;
	};

	
	Object[] DUST_BOOL = {DUST_CONST_TRUE, DUST_CONST_FALSE, "yes", "no"};

	interface DustProcessor<ValType, RetType> {
		RetType process(ValType handle, Object... hints);
		default void begin(Object... hints) {}
		default void end(Object... hints) {}
	}
	
	DustProcessor<DustHandle, Boolean> NO_FILTER = new DustProcessor<DustHandle, Boolean>() {
		@Override
		public Boolean process(DustHandle handle, Object... hints) {
			return true;
		}
	};
	
	interface DustCreator<Type> {
		Type create(Object key, Object... hints);
		default void initNew(Type item, Object key, Object... hints) {}
	}
	
	class DustCreatorSimple<Type> implements DustCreator<Type> {
		
		Class cc;
		
		public DustCreatorSimple(Class cc) {
			this.cc = cc;
		}

		@Override
		public Type create(Object key, Object... hints) {
			try {
				return (Type) cc.getDeclaredConstructor().newInstance();
			} catch (Throwable e) {
				return DustException.wrap(e, key, hints);
			}
		}
	}
	
	DustCreator<Map> MAP_CREATOR = new DustCreatorSimple<>(HashMap.class);
	DustCreator<Set> SET_CREATOR = new DustCreatorSimple<>(HashSet.class);
	DustCreator<Map> SORTEDMAP_CREATOR = new DustCreatorSimple<>(TreeMap.class);
	DustCreator<Set> SORTEDSET_CREATOR = new DustCreatorSimple<>(TreeSet.class);
	DustCreator<ArrayList> ARRAY_CREATOR = new DustCreatorSimple<>(ArrayList.class);

}
