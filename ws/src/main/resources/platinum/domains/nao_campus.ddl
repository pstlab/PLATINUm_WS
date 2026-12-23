DOMAIN NAO_CAMPUS {

	TEMPORAL_MODULE tm = [0, 1000], 100;
	
	// User ID
	PAR_TYPE EnumerationParameterType user = {
		u1, u2, u3
	};

	PAR_TYPE EnumerationParameterType question = {
		sp1, sp2, sp3, sp4, sp5, sp6, sp7, sp8, sp9, sp10, sp11, sp12, sp13
	};
	
	// Check IDs of exercises
	PAR_TYPE EnumerationParameterType exercise = {
		cms1, cms2, cms3, cms4, cms5, cms6, cms7, cms8
	};
	
	// Check IDs of static messages
	PAR_TYPE EnumerationParameterType utterrance = {
		presentation, closing
	};
	
	
	// State Variable of the functional interface of the NAO within the scenario
	COMP_TYPE SingletonStateVariable NaoControllerType(
		Idle(), 
		_Explain(exercise, user), 
		_Show(exercise, user),
		_Say(utterrance, user), 
		_Listen(user), 
		_Ask(question, user)
	) {
		
		VALUE Idle() [1, +INF] 
		MEETS {
			_Explain(?e, ?u);
			_Show(?e, ?u);
			_Say(?t, ?u);
			_Ask(?q, ?u);
			_Listen(?u);
		}
		
		VALUE _Explain(?e, ?u) [5, 50]
		MEETS {
			Idle();
		}
		
		VALUE _Show(?e, ?u) [10, 50]
		MEETS {
			Idle();
		}
		
		VALUE _Say(?t, ?u) [1, 50]
		MEETS {
			Idle();
		}
		
		VALUE _Listen(?u) [1, 50]
		MEETS {
			Idle();
		}

		VALUE _Ask(?q, ?u) [2, 50]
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
		Idle(), 
		OpenProfile(user), 
		OpenRehab(user), 
		Assess(question, user), 
		Introduce(exercise, user),
		Administrate(exercise, user), 
		CloseProfile(user),
		CloseRehab(user)
	) {
		
		VALUE Idle() [1, +INF]
		MEETS {
			OpenProfile(?u);
			OpenRehab(?u);

			Assess(?q, ?u);
			Introduce(?e, ?u);
			Administrate(?e, ?u);
			
			CloseProfile(?u);
			CloseRehab(?u);
		}

		VALUE Assess(?q, ?u) [1, +INF]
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

		VALUE Introduce(?e, ?u) [1, +INF]
		MEETS {
			Idle();
		}
	}
	
	COMP_TYPE SingletonStateVariable RehabilitationProcessType(
		Idle(), 
		SPADI(user),
		CMS(user),
		Rehab(user)
	) {
	
		VALUE Idle() [1, +INF]
		MEETS {
			SPADI(?u);
			CMS(?u);
			Rehab(?u);
		}
		
		VALUE SPADI(?u) [1, +INF]
		MEETS {
			Idle();
		}

		VALUE CMS(?u) [1, +INF]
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

		VALUE SPADI(?user) {
		
			// OPTIONAL - opening message 
			s0 <!> InteractionFlow.items.OpenProfile(?u00);
			
			// ask questions 
			d0 <!> InteractionFlow.items.Assess(?q1, ?u0);
			d1 <!> InteractionFlow.items.Assess(?q2, ?u1);
			d2 <!> InteractionFlow.items.Assess(?q3, ?u2);
			d3 <!> InteractionFlow.items.Assess(?q4, ?u3);
			d4 <!> InteractionFlow.items.Assess(?q5, ?u4);
			d5 <!> InteractionFlow.items.Assess(?q6, ?u5);
			d6 <!> InteractionFlow.items.Assess(?q7, ?u6);
			d7 <!> InteractionFlow.items.Assess(?q8, ?u7);
			d8 <!> InteractionFlow.items.Assess(?q9, ?u8);
			d9 <!> InteractionFlow.items.Assess(?q10, ?u9);
			d10 <!> InteractionFlow.items.Assess(?q11, ?u10);
			d11 <!> InteractionFlow.items.Assess(?q12, ?u11);
			d12 <!> InteractionFlow.items.Assess(?q13, ?u12);
			
			// OPTIONAL - closing message 
			s1 <!> InteractionFlow.items.CloseProfile(?u01);
			
			
			// ordering
			s0 BEFORE [1, +INF] d0;
			
			// profiling flow
			d0 BEFORE [1, +INF] d1;
			d1 BEFORE [1, +INF] d2;
			d2 BEFORE [1, +INF] d3;
			d3 BEFORE [1, +INF] d4;
			d4 BEFORE [1, +INF] d5;
			d5 BEFORE [1, +INF] d6;
			d6 BEFORE [1, +INF] d7;
			d7 BEFORE [1, +INF] d8;
			d8 BEFORE [1, +INF] d9;
			d9 BEFORE [1, +INF] d10;
			d10 BEFORE [1, +INF] d11;
			d11 BEFORE [1, +INF] d12;
			d12 BEFORE [1, +INF] s1;

			CONTAINS [0, +INF] [0, +INF] s0;
			CONTAINS [0, +INF] [0, +INF] s1;
			
			// bind user
			?u00 = ?user;
			?u01 = ?user;
			?u0 = ?user;
			?u1 = ?user;
			?u2 = ?user;
			?u3 = ?user;
			?u4 = ?user;
			?u5 = ?user;
			?u6 = ?user;
			?u7 = ?user;
			?u8 = ?user;
			?u9 = ?user;
			?u10 = ?user;
			?u11 = ?user;
			?u12 = ?user;
						
			// bind questions
			?q1 = sp1;
			?q2 = sp2; 
			?q3 = sp3; 
			?q4 = sp4;
			?q5 = sp5;
			?q6 = sp6;
			?q7 = sp7;
			?q8 = sp8;
			?q9 = sp9;
			?q10 = sp10;
			?q11 = sp11;
			?q12 = sp12;
			?q13 = sp13;
		}

		VALUE CMS(?user) {
		
			// OPTIONAL - opening message 
			s0 <!> InteractionFlow.items.OpenProfile(?u00);
		
			// explain physical exercises
			d13 <!> InteractionFlow.items.Introduce(?e1, ?u13);
			d14 <!> InteractionFlow.items.Introduce(?e2, ?u14);
			d15 <!> InteractionFlow.items.Introduce(?e3, ?u15);
			d16 <!> InteractionFlow.items.Introduce(?e4, ?u16);
			d17 <!> InteractionFlow.items.Introduce(?e5, ?u17);
			d18 <!> InteractionFlow.items.Introduce(?e6, ?u18);
			d19 <!> InteractionFlow.items.Introduce(?e7, ?u19);
			d20 <!> InteractionFlow.items.Introduce(?e8, ?u20);
			
			// OPTIONAL - closing message 
			s1 <!> InteractionFlow.items.CloseProfile(?u01);
			
			
			// ordering
			s0 BEFORE [1, +INF] d13;
			
			// profiling flow
			d13 BEFORE [1, +INF] d14;
			d14 BEFORE [1, +INF] d15;
			d15 BEFORE [1, +INF] d16;
			d16 BEFORE [1, +INF] d17;
			d17 BEFORE [1, +INF] d18;
			d18 BEFORE [1, +INF] d19;
			d19 BEFORE [1, +INF] d20;

			d20 BEFORE [1, +INF] s1;

			CONTAINS [0, +INF] [0, +INF] s0;
			CONTAINS [0, +INF] [0, +INF] s1;
			
			// bind user
			?u00 = ?user;
			
			?u13 = ?user;
			?u14 = ?user;
			?u15 = ?user;
			?u16 = ?user;
			?u17 = ?user;
			?u18 = ?user;
			?u19 = ?user;
			?u20 = ?user;

			// bind exercises
			?e1 = cms1;
			?e2 = cms2;
			?e3 = cms3;
			?e4 = cms4;
			?e5 = cms5;
			?e6 = cms6;
			?e7 = cms7;
			?e8 = cms8;
		}	
	}
	
	
	SYNCHRONIZE InteractionFlow.items {

		VALUE Assess(?q, ?u) {

			d0 <!> NaoController.actions._Ask(?q0, ?u0);

			EQUALS d0;

			// set user
			?u0 = ?u;

			// set question
			?q0 = ?q;
		}
	
		VALUE  Introduce(?ex, ?u) {
		
			d0 <!> NaoController.actions._Explain(?e0, ?u0);
			d1 <!> NaoController.actions._Show(?e1, ?u1);
			d2 <!> KinematicMonitoring.commands._Monitor(?e2);
			
			CONTAINS [0, +INF] [0, +INF] d0;
			CONTAINS [0, +INF] [0, +INF] d1;
			CONTAINS [0, +INF] [0, +INF] d2;
			
			d1 START-START [0, 0] d2;
			
			// set user
			?u0 = ?u;
			?u1 = ?u;
			
			// set exercise
			?e0 = ?ex;
			?e1 = ?ex;
			?e2 = ?ex;
		}
		
		VALUE  Administrate(?ex, ?u) {
		
			d0 <!> KinematicMonitoring.commands._Monitor(?e0, ?u0);
			d1 <!> NaoController.actions._Show(?e1, ?u1);
			
			CONTAINS [0, +INF] [0, +INF] d0;
			CONTAINS [0, +INF] [0, +INF] d1;

			// set monitoring time interval
			d1 START-START [0, 0] d0;
			
			// set user
			?u0 = ?u;
			?u1 = ?u;
			
			// set exercise
			?e0 = ?ex;
			?e1 = ?ex;
		}
		
		VALUE OpenProfile(?u) {
		
			d0 <!> NaoController.actions._Say(?t0, ?u0);
			
			EQUALS d0;
			
			// set user
			?u0 = ?u;
			
			// set text
			?t0 = presentation;
		}
		
		VALUE  CloseProfile(?u) {
		
			d0 <!> NaoController.actions._Say(?t0, ?u0);
			
			EQUALS d0;
			
			// set user
			?u0 = ?u;
			
			// set text
			?t0 = closing;
		}
		
		
		VALUE  OpenRehab(?u) {
		
			d0 <!> NaoController.actions._Say(?t0, ?u0);
			
			EQUALS d0;
			
			// set user
			?u0 = ?u;
			
			// set text
			?t0 = presentation;
		}
		
		VALUE  CloseRehab(?u) {
		
			d0 <!> NaoController.actions._Say(?t0, ?u0);
			
			EQUALS d0;
			
			// set user
			?u0 = ?u;
			
			// set text
			?t0 = closing;
		}
	}
	
}

