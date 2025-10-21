DOMAIN prova {

	TEMPORAL_MODULE temporal_module = [0, 100], 100;

	COMP_TYPE SingletonStateVariable Goal (Idle(), process_1121(), process_1122(), process_0218()) {

		VALUE Idle() [1, +INF]
		MEETS {
			process_1121();
	        process_1122();
	        process_0218();
		}

		VALUE process_1121() [1, +INF]
		MEETS {
			Idle();
		}

		VALUE process_1122() [1, +INF]
		MEETS {
			Idle();
        }

        VALUE process_0218() [1, +INF]
		MEETS {
			Idle();
        }
	}

    COMPONENT goal { FLEXIBLE method(functional) } : Goal;

	COMP_TYPE SingletonStateVariable Process (Idle(),
	          Disassembly_p1(), Assembly_p1(),
	          Disassembly_p2(), Assembly_p2()) {
        VALUE Idle() [1, +INF]
		MEETS {
			Disassembly_p1();
			Disassembly_p2();
        }

		VALUE Disassembly_p1() [1, +INF]
		MEETS {
			Assembly_p1();
        }

		VALUE Assembly_p1() [1, +INF]
		MEETS {
			Idle();
        }

        VALUE Disassembly_p2() [1, +INF]
		MEETS {
			Assembly_p2();
        }

		VALUE Assembly_p2() [1, +INF]
		MEETS {
			Idle();
        }
	}

    COMPONENT process { FLEXIBLE method(functional) } : Process;

    COMP_TYPE SingletonStateVariable taskType (Idle(),
	    PickPlace_p0p1(), PickPlace_p1p2(), PickPlace_p2p3(),
        Release_p1(), Release_p2(),
		Assembly_p1(), Assembly_p2(),
		Disassembly_p1(), Disassembly_p2() ) {

		VALUE Idle() [1, +INF]
		MEETS {
	        PickPlace_p0p1();
	        PickPlace_p1p2();
	        PickPlace_p2p3();
			Release_p1();
		    Release_p2();
		    Assembly_p1();
		    Assembly_p2();
		    Disassembly_p1();
		    Disassembly_p2();
        }

        VALUE PickPlace_p0p1() [1, +INF]
        MEETS {
            Idle();
        }

        VALUE PickPlace_p1p2() [1, +INF]
            MEETS {
                Idle();
        }

        VALUE PickPlace_p2p3() [1, +INF]
            MEETS {
                Idle();
        }

		VALUE Release_p1() [1, +INF]
		MEETS {
			Idle();
        }

        VALUE Release_p2() [1, +INF]
            MEETS {
                Idle();
        }

        VALUE Assembly_p1() [1, +INF]
            MEETS {
                Idle();
        }

        VALUE Assembly_p2() [1, +INF]
            MEETS {
                Idle();
        }

        VALUE Disassembly_p1() [1, +INF]
            MEETS {
                Idle();
        }

        VALUE Disassembly_p2() [1, +INF]
            MEETS {
                Idle();
        }
	}

    COMPONENT Tasks { FLEXIBLE task(functional) } : taskType;

	COMP_TYPE SingletonStateVariable humanType (Idle(),
	    PickPlace_p0p1(), PickPlace_p1p2(), PickPlace_p2p3(),
        Release_p1(), Release_p2(),
		Assembly_p1(), Assembly_p2(),
		Disassembly_p1(), Disassembly_p2() ) {

		VALUE Idle() [1, +INF]
		MEETS {
	        PickPlace_p0p1();
	        PickPlace_p1p2();
	        PickPlace_p2p3();
			Release_p1();
		    Release_p2();
		    Assembly_p1();
		    Assembly_p2();
		    Disassembly_p1();
		    Disassembly_p2();
        }

        VALUE PickPlace_p0p1() [5, 15]
        MEETS {
            Idle();
        }

        VALUE PickPlace_p1p2() [8, 12]
            MEETS {
                Idle();
        }

        VALUE PickPlace_p2p3() [5, 11]
            MEETS {
                Idle();
        }

		VALUE Release_p1() [3, 6]
		MEETS {
			Idle();
        }

        VALUE Release_p2() [10, 12]
            MEETS {
                Idle();
        }

        VALUE Assembly_p1() [7, 10]
            MEETS {
                Idle();
        }

        VALUE Assembly_p2() [5, 8]
            MEETS {
                Idle();
        }

        VALUE Disassembly_p1() [3, 8]
            MEETS {
                Idle();
        }

        VALUE Disassembly_p2() [6, 9]
            MEETS {
                Idle();
        }
	}

    COMPONENT Human { FLEXIBLE task(primitive) } : humanType;

	COMP_TYPE SingletonStateVariable robotType (Idle(),
		Release_p1(), Release_p2(),
		Assembly_p1(), Assembly_p2(),
		Disassembly_p1(), Disassembly_p2() ) {

		VALUE Idle() [1, +INF]
		MEETS {
			Release_p1();
		    Release_p2();
		    Assembly_p1();
		    Assembly_p2();
		    Disassembly_p1();
		    Disassembly_p2();
		}

		VALUE Release_p1() [2, 3]
		MEETS {
			Idle();
		}

        VALUE Release_p2() [2, 3]
            MEETS {
                Idle();
        }

        VALUE Assembly_p1() [1, 8]
            MEETS {
                Idle();
        }

        VALUE Assembly_p2() [1, 8]
            MEETS {
                Idle();
        }

        VALUE Disassembly_p1() [1, 7]
            MEETS {
                Idle();
        }

        VALUE Disassembly_p2() [1, 7]
            MEETS {
                Idle();
        }

	}

	COMPONENT Robot { FLEXIBLE task(primitive) } : robotType;

	SYNCHRONIZE goal.method {
		VALUE process_1121() {
			t0 <!> process.method.Disassembly_p1();
			t1 <!> process.method.Assembly_p1();

			CONTAINS [0, +INF] [0, +INF] t0;
			CONTAINS [0, +INF] [0, +INF] t1;
			//t0 BEFORE [0, +INF] t1;
		}

		VALUE process_1121() {
			t0 <!> process.method.Disassembly_p2();
			t1 <!> process.method.Assembly_p2();

			CONTAINS [0, +INF] [0, +INF] t0;
			CONTAINS [0, +INF] [0, +INF] t1;
			//t0 BEFORE [0, +INF] t1;
        }
	}

	SYNCHRONIZE process.method {
		VALUE Disassembly_p1() {
			t0 <!> Tasks.task.PickPlace_p0p1();
		    t1 <!> Tasks.task.Disassembly_p1();
		    t2 <!> Tasks.task.Release_p1();

			CONTAINS [0, +INF] [0, +INF] t0;
			CONTAINS [0, +INF] [0, +INF] t1;
			CONTAINS [0, +INF] [0, +INF] t2;
			t0 BEFORE [0, +INF] t1;
			t1 BEFORE [0, +INF] t2;
        }

		VALUE Disassembly_p2() {
			t0 <!> Tasks.task.PickPlace_p0p1();
			t1 <!> Tasks.task.PickPlace_p1p2();
            t2 <!> Tasks.task.Disassembly_p2();
		    t3 <!> Tasks.task.Release_p2();

			CONTAINS [0, +INF] [0, +INF] t0;
			CONTAINS [0, +INF] [0, +INF] t1;
			CONTAINS [0, +INF] [0, +INF] t2;
			CONTAINS [0, +INF] [0, +INF] t3;
			t0 BEFORE [0, +INF] t1;
			t1 BEFORE [0, +INF] t2;
			t2 BEFORE [0, +INF] t3;
        }

        VALUE Assembly_p1() {
		    t0 <!> Tasks.task.Assembly_p1();
			t1 <!> Tasks.task.PickPlace_p1p2();
			t2 <!> Tasks.task.PickPlace_p2p3();

			CONTAINS [0, +INF] [0, +INF] t0;
			CONTAINS [0, +INF] [0, +INF] t1;
			CONTAINS [0, +INF] [0, +INF] t2;
			t0 BEFORE [0, +INF] t1;
			t1 BEFORE [0, +INF] t2;
        }

        VALUE Assembly_p2() {
		    t0 <!> Tasks.task.Assembly_p2();
			t1 <!> Tasks.task.PickPlace_p2p3();

			CONTAINS [0, +INF] [0, +INF] t0;
			CONTAINS [0, +INF] [0, +INF] t1;
			t0 BEFORE [0, +INF] t1;
        }
	}

    SYNCHRONIZE Tasks.task {
        VALUE Release_p1() {
            t0 <!> Robot.task.Release_p1();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Release_p1() {
            t0 <!> Human.task.Release_p1();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Release_p2() {
            t0 <!> Robot.task.Release_p2();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Release_p2() {
            t0 <!> Human.task.Release_p2();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Assembly_p1() {
            t0 <!> Robot.task.Assembly_p1();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Assembly_p1() {
            t0 <!> Human.task.Assembly_p1();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Assembly_p2() {
            t0 <!> Robot.task.Assembly_p2();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Assembly_p2() {
            t0 <!> Human.task.Assembly_p2();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Disassembly_p1() {
            t0 <!> Robot.task.Disassembly_p1();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Disassembly_p1() {
            t0 <!> Human.task.Disassembly_p1();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Disassembly_p2() {
            t0 <!> Robot.task.Disassembly_p2();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE Disassembly_p2() {
            t0 <!> Human.task.Disassembly_p2();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE PickPlace_p0p1() {
            t0 <!> Human.task.PickPlace_p0p1();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE PickPlace_p1p2() {
            t0 <!> Human.task.PickPlace_p1p2();
            CONTAINS [0, +INF] [0, +INF] t0;
        }

        VALUE PickPlace_p2p3() {
            t0 <!> Human.task.PickPlace_p2p3();
            CONTAINS [0, +INF] [0, +INF] t0;
        }
    }
}