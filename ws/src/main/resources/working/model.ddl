DOMAIN NAO_CAMPUS {

	TEMPORAL_MODULE tm = [0, 100], 100;
	
	// User ID
	PAR_TYPE EnumerationParameterType user = {
		u1, u2, u3
	};
	
	// Check IDs of exercises
	PAR_TYPE EnumerationParameterType exercise = {
		ex1, ex2, ex3, ex4
	};
	
	// Check IDs of static messages
	PAR_TYPE EnumerationParameterType utterrance = {
		oprofile, cprofile, 
		ex1start, ex1end,
		ex2start, ex2end,
		ex3start, ex3end,
		exstart, exend,
		orehab, crehab
	};
	
	
	// State Variable of the functional interface of the NAO within the scenario
	COMP_TYPE SingletonStateVariable NaoControllerType(
		Idle(), _Explain(exercise, user), _Show(exercise, user), _Say(utterrance, user), _Listen(user)
	) {
		
		VALUE Idle() [1, +INF] 
		MEETS {
			_Explain(?e, ?u);
			_Show(?e, ?u);
			_Say(?t, ?u);
			_Listen(?u);
		}
		
		VALUE _Explain(?e, ?u) [5, 10]
		MEETS {
			Idle();
		}
		
		VALUE _Show(?e, ?u) [5, 20]
		MEETS {
			Idle();
		}
		
		VALUE _Say(?t, ?u) [2, 10]
		MEETS {
			Idle();
		}
		
		VALUE _Listen(?u) [1, 20]
		MEETS {
			Idle();
		}
	}
	
	
	// State variable of the camera node monitoring the physical execution of the exercise
	COMP_TYPE SingletonStateVariable KinematicMonitoringType(
		Idle(), _Monitor(exercise)
	) {
	
		VALUE Idle() [1, +INF] 
		MEETS {
			_Monitor(?e);
		}
		
		VALUE _Monitor(?e) [5, 10]
		MEETS {
			Idle();
		}
	}
	
	
	COMP_TYPE SingletonStateVariable InteractionFlowType(
		Idle(), Assess(exercise, user), Administrate(exercise, user), 
		OpenProfile(user), CloseProfile(user),
		OpenRehab(user), CloseRehab(user)
	) {
		
		VALUE Idle() [1, +INF]
		MEETS {
			Assess(?e, ?us);
			Administrate(?e, ?u);
			OpenProfile(?u);
			CloseProfile(?u);
			OpenRehab(?u);
			CloseRehab(?u);
		}

		VALUE Assess(?e, ?u) [1, +INF]
		MEETS {
			Idle();
		}
		
		VALUE Administrate(?e, ?u) [1, +INF]
		MEETS {
			Idle();
		}
		
		VALUE OpenProfile(?u) [1, +INF]
		MEETS {
			Idle();
		}
		
		VALUE CloseProfile(?u) [1, +INF]
		MEETS {
			Idle();
		}
		
		VALUE OpenRehab(?u) [1, +INF]
		MEETS {
			Idle();
		}
		
		VALUE CloseRehab(?u) [1, +INF]
		MEETS {
			Idle();
		}
	}
	
	COMP_TYPE SingletonStateVariable RehabilitationProcessType(
		Idle(), Profile(user), Rehab(user)
	) {
	
		VALUE Idle() [1, +INF]
		MEETS {
			Profile(?u);
			Rehab(?u);
		}
		
		VALUE Profile(?u) [1, +INF]
		MEETS {
			Idle();
		}
		
		VALUE Rehab(?u) [1, +INF]
		MEETS {
			Idle();
		}
	}
	
	
	COMPONENT RehabilitationProcess {FLEXIBLE session(functional)} : RehabilitationProcessType;
 	COMPONENT InteractionFlow {FLEXIBLE items(primitive)} : InteractionFlowType;
 	COMPONENT KinematicMonitoring {FLEXIBLE commands(primitive)} : KinematicMonitoringType;
 	COMPONENT NaoController {FLEXIBLE actions(primitive)} : NaoControllerType;

	SYNCHRONIZE RehabilitationProcess.session {

		VALUE Profile(?user) {
		
			// OPTIONAL - opening message 
			s0 <!> InteractionFlow.items.OpenProfile(?u00);
			
			// structure of the robot-based profiling 
			d0 <!> InteractionFlow.items.Assess(?e1, ?u1);
			d1 <!> InteractionFlow.items.Assess(?e2, ?u2);
			d2 <!> InteractionFlow.items.Assess(?e3, ?u3);
			d3 <!> InteractionFlow.items.Assess(?e4, ?u4);
			
			// OPTIONAL - closing message 
			s1 <!> InteractionFlow.items.CloseProfile(?u01);
			
			CONTAINS [0, +INF] [0, +INF] s0;
			CONTAINS [0, +INF] [0, +INF] s1;
			
			// ordering
			s0 BEFORE [0, +INF] d0;
			d0 BEFORE [0, +INF] d1;
			d1 BEFORE [0, +INF] d2;
			d2 BEFORE [0, +INF] d3;
			d3 BEFORE [0, +INF] s1;
			
			// set user
			?u00 = ?user;
			?u01 = ?user;
			?u1 = ?user;
			?u2 = ?user;
			?u3 = ?user;
			?u4 = ?user;
			
			// set exercises
			?e1 = ex1;
			?e2 = ex2;
			?e3 = ex3;
			?e4 = ex4;
		}
				
		VALUE Rehab(?user) {
		
			// OPTIONAL - opening message 
			s0 <!> InteractionFlow.items.OpenRehab(?u00);
			
			// structure of the robot-based profiling 
			d0 <!> InteractionFlow.items.Administrate(?e1, ?u1);
			d1 <!> InteractionFlow.items.Administrate(?e2, ?u2);
			d2 <!> InteractionFlow.items.Administrate(?e3, ?u3);
			d3 <!> InteractionFlow.items.Administrate(?e4, ?u4);
			
			// OPTIONAL - closing message 
			s1 <!> InteractionFlow.items.CloseRehab(?u01);
			
			CONTAINS [0, +INF] [0, +INF] s0; 
			CONTAINS [0, +INF] [0, +INF] d0;
			CONTAINS [0, +INF] [0, +INF] d1;
			CONTAINS [0, +INF] [0, +INF] d2;
			CONTAINS [0, +INF] [0, +INF] d3;
			CONTAINS [0, +INF] [0, +INF] s1;

			// ordering
			s0 BEFORE [0, +INF] d0;
			d0 BEFORE [0, +INF] d1;
			d1 BEFORE [0, +INF] d2;
			d2 BEFORE [0, +INF] d3;
			d3 BEFORE [0, +INF] s1;
			
			// set user
			?u00 = ?user;
			?u01 = ?user;
			?u1 = ?user;
			?u2 = ?user;
			?u3 = ?user;
			?u4 = ?user;
			
			// set exercises
			?e1 = ex1;
			?e2 = ex2;
			?e3 = ex3;
			?e3 = ex4;
		}
		
	}
	
	
	SYNCHRONIZE InteractionFlow.items {
	
		VALUE  Assess(?ex, ?u) {
		
			d0 <!> NaoController.actions._Explain(?e0, ?u0);
			d1 <!> NaoController.actions._Show(?e1, ?u1);
			
			CONTAINS [0, +INF] [0, +INF] d0;
			CONTAINS [0, +INF] [0, +INF] d1;
			
			d0 BEFORE [0, +INF] d1;
			
			// set user
			?u0 = ?u;
			?u1 = ?u;
			
			// set exercise
			?e0 = ?ex;
			?e1 = ?ex;
		}
		
		VALUE  Administrate(?ex, ?u) {
		
			d0 <!> KinematicMonitoring.commands._Monitor(?e0, ?u0);
			d1 <!> NaoController.actions._Show(?e1, ?u1);
			
			CONTAINS [0, +INF] [0, +INF] d0;
			CONTAINS [0, +INF] [0, +INF] d1;

			// set monitoring time interval
			d0 DURING [0, +INF] [0, +INF] d1;			
			
			// set user
			?u0 = ?u;
			?u1 = ?u;
			
			// set exercise
			?e0 = ?ex;
			?e1 = ?ex;
		}
		
		VALUE  OpenProfile(?u) {
		
			d0 <!> NaoController.actions._Say(?t0, ?u0);
			
			CONTAINS [0, +INF] [0, +INF] d0;
			
			// set user
			?u0 = ?u;
			
			// set text
			?t0 = oprofile;
		}
		
		VALUE  CloseProfile(?u) {
		
			d0 <!> NaoController.actions._Say(?t0, ?u0);
			
			CONTAINS [0, +INF] [0, +INF] d0;
			
			// set user
			?u0 = ?u;
			
			// set text
			?t0 = cprofile;
		}
		
		
		VALUE  OpenRehab(?u) {
		
			d0 <!> NaoController.actions._Say(?t0, ?u0);
			
			CONTAINS [0, +INF] [0, +INF] d0;
			
			// set user
			?u0 = ?u;
			
			// set text
			?t0 = orehab;
		}
		
		VALUE  CloseRehab(?u) {
		
			d0 <!> NaoController.actions._Say(?t0, ?u0);
			
			CONTAINS [0, +INF] [0, +INF] d0;
			
			// set user
			?u0 = ?u;
			
			// set text
			?t0 = crehab;
		}
	}
	
}

