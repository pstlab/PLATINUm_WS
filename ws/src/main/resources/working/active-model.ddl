DOMAIN TRIFFID_INTEGRATION { 

    TEMPORAL_MODULE tm = [0, 10000], 100;

    PAR_TYPE NumericParameterType radius = [1, 100];

    PAR_TYPE EnumerationParameterType activate = {
        true, false
    };

    PAR_TYPE EnumerationParameterType object = {
        something
    };

    PAR_TYPE EnumerationParameterType help = {
        medical
    };
 

    // symbols of detected entities
    PAR_TYPE EnumerationParameterType entity = {
        home,                                       // default home location (hardcoded) 
        f0, f1, f2, f3,                             // objects perceived by the system
        tp1, tp2, tp3, tp4, tp5, tp6, tp7, tp8,      // annotated locations for testing (points)
        ta1, ta2, ta3, ta4,                         // annotated locations for testing (areas)
        tg1, tg2, tg3, tg4, tg5, tg6, tg7, tg8      // point in GNSS coordinates
    };

    COMP_TYPE SingletonStateVariable TestType(
        Idle(),
        SimTest(),
        IntegrationTest1(),
        IntegrationTest2(),
        FreezeActivateTest(),
        FreezeDeactivateTest(),
        NavigateTest(entity),
        ExploreTest(entity),
        StopTest()
    ) {

        VALUE Idle() [1, +INF]
        MEETS {
            SimTest();
            IntegrationTest1();
            IntegrationTest2();
            NavigateTest(?e);
            ExploreTest(?e);
            FreezeActivateTest();
            FreezeDeactivateTest();
            StopTest();
        }

        VALUE SimTest() [1, +INF]
        MEETS {
            Idle();
        }

        VALUE IntegrationTest1() [1, +INF]
        MEETS {
            Idle();
        }

        VALUE IntegrationTest2() [1, +INF]
        MEETS {
            Idle();
        }

        VALUE NavigateTest(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ExploreTest(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE FreezeActivateTest() [1, +INF]
        MEETS {
            Idle();
        }

        VALUE FreezeDeactivateTest() [1, +INF]
        MEETS {
            Idle();
        }

        VALUE StopTest() [1, +INF]
        MEETS {
            Idle();
        }
    }

    COMP_TYPE SingletonStateVariable MissionType(
        Idle(),
        Assessment(entity),
        Materials(entity),
        Medical(entity),
        Monitoring(entity),
        Reconnaissance(entity),
        Rescue(entity), 
        Search(entity),
        Stabilization(entity)
    ) {

        VALUE Idle() [1, +INF]
        MEETS {
            Assessment(?e);
            Materials(?e);
            Medical(?e);
            Monitoring(?e);
            Reconnaissance(?e);
            Rescue(?e);
            Search(?e);
            Stabilization(?e);
        }

        VALUE Assessment(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE Materials(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE Medical(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE Monitoring(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE Reconnaissance(?e) [1, +INF]
        MEETS {
            Idle();
        }
        
        VALUE Rescue(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE Search(?e) [1, +INF]
        MEETS {
            Idle();
        }
        
        VALUE Stabilization(?e) [1, +INF]
        MEETS {
            Idle();
        }
    }

    COMP_TYPE SingletonStateVariable GroundVehicleType(
        Idle(), 
        _Emergency(activate),
        
        _Explore(entity),

        _Follow(),

        _Freeze(activate),
        
        _Help(entity, help), 
        
        _NavigateTo(entity), 
        
        _Retreat(activate), 
        
        _ReturnToBase(activate),
        _ReturnToBaseFetch(activate, object),
        
        _Stop()
    ) {

        VALUE Idle() [1, +INF]
        MEETS {
            _Emergency(?a);
            _Explore(?e);
            _Follow();
            _Freeze(?a);
            _Help(?e, ?h);
            _NavigateTo(?e);
            _Retreat(?a);
            _ReturnToBase(?a);
            _ReturnToBaseFetch(?a, ?o);
            _Stop();
        }

        VALUE _Emergency(?a) [1, 10]
        MEETS {
            Idle();
        }

        VALUE _Explore(?e) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _Follow() [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _Freeze(?a) [1, 10]
        MEETS {
            Idle();
        }

        VALUE _Help(?a, ?h) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _NavigateTo(?e) [6, 1000]
        MEETS {
            Idle();
        }

        VALUE _Retreat(?a) [1, 10]
        MEETS {
            Idle();
        }

        VALUE _ReturnToBase(?a) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _ReturnToBaseFetch(?a, ?o) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _Stop() [1, 10]
        MEETS {
            Idle();
        }
    }

    COMP_TYPE SingletonStateVariable AerialVehicleType(
        Idle(), 
        Explore(entity),
        NavigateTo(entity),
        ReturnToBase()
    ) {

        VALUE Idle() [1, +INF]
        MEETS {
            Explore(?e);
            NavigateTo(?e);
            ReturnToBase();
        }

        VALUE Explore(?e) [60, 150]
        MEETS {
            Idle();
        }

        VALUE NavigateTo(?e) [20, 1000]
        MEETS {
            Idle();
        }

        VALUE ReturnToBase() [60, 150]
        MEETS {
            Idle();
        }
    }

    COMPONENT Test {FLEXIBLE requests(functional)} : TestType;
    COMPONENT Mission {FLEXIBLE goal(functional)} : MissionType;
    COMPONENT UGV {FLEXIBLE tasks(primitive)} : GroundVehicleType;
    COMPONENT UAV {FLEXIBLE commands(primitive)} : AerialVehicleType;


    SYNCHRONIZE Test.requests {

        VALUE SimTest() {

            d0 <?> UGV.tasks.Idle();                // precondition
            d1 UGV.tasks._NavigateTo(?p1);          // do navigate to target position
            d2 UGV.tasks._NavigateTo(?p2);              // activate freeze
            d3 UGV.tasks._NavigateTo(?p3);              // deactivate freeze
        

            MET-BY d0;


            ?p1 = tp1;
            ?p2 = tp2;
            ?p3 = tp3;
        }

        // navigate request assigned to UGV
        VALUE IntegrationTest1() {

            d1 UGV.tasks._Explore(?area);
            d2 UGV.tasks._ReturnToBase(?p2);

            CONTAINS [0, +INF] [0, +INF] d1;
            d1 BEFORE [0, +INF] d2;

            ?area = ta1;
            ?p2 = true;
        }

        VALUE IntegrationTest2() {

            d1 UGV.tasks._NavigateTo(?p1);
            d2 UGV.tasks._NavigateTo(?p2);
            d3 UGV.tasks._NavigateTo(?p3);

            d4 UGV.tasks._ReturnToBase(?p4);

            d1 BEFORE [0,+INF] d2;
            d2 BEFORE [0,+INF] d3;
            d3 BEFORE [0, +INF] d4;

            ?p1 = tg1;
            ?p2 = tg2;
            ?p3 = tg3;
            ?p4 = true;
        }

        VALUE NavigateTest(?g) {

            d0 <?> UGV.tasks.Idle();                // precondition
            d1 UGV.tasks._NavigateTo(?p1);          // do navigate to target position

            MET-BY d0;

            d0 BEFORE [0, +INF] d1;
            
            ?p1 = ?g;
        }

        // navigate request assigned to UGV
        VALUE ExploreTest(?e) {

            d1 UGV.tasks._Explore(?area);
            d2 UGV.tasks._ReturnToBase(?p2);

            CONTAINS [0, +INF] [0, +INF] d1;
            d1 BEFORE [0, +INF] d2;

            ?area = ?e;
            ?p2 = true;
        }

        VALUE FreezeActivateTest() {

            d0 <?> UGV.tasks.Idle();                // precondition
            d1 UGV.tasks._Freeze(?act);           // effect

            MET-BY d0;
            EQUALS d1;

            ?act = true;
        }

        VALUE FreezeDeactivateTest() {

            d0 <?> UGV.tasks.Idle();                // precondition
            d1 UGV.tasks._Freeze(?act);           // effect

            MET-BY d0;
            EQUALS d1;

            ?act = false;
        }

        VALUE StopTest() {

            d0 <?> UGV.tasks.Idle();        // precondition
            d1 UGV.tasks._Stop();            // effect

            MET-BY d0;
            EQUALS d1;
        }
    }
}
