DOMAIN TRIFFID_INTEGRATION { 

    TEMPORAL_MODULE tm = [0, 10000], 100;

    // symbols of detected entities
    PAR_TYPE EnumerationParameterType entity = {
        home,                   // default home location (hardcoded) 
        f0, f1, f2, f3,          // objects perceived by the system
        tp1, tp2, tp3, tp4,     // annotated locations for testing (points)
        ta1, ta2, ta3, ta4     // annotated locations for testing (areas)
    };

    COMP_TYPE SingletonStateVariable TestType(
        Idle(),
        NavigateTest(entity),
        ExploreTest(entity),
        NavigateGNSSTest(entity),
        ExploreGNSSTest(entity)
    ) {

        VALUE Idle() [1, +INF]
        MEETS {
            NavigateTest(?e);
            ExploreTest(?e);
            NavigateGNSSTest(?e);
            ExploreGNSSTest(?e);
        }

        VALUE NavigateTest(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ExploreTest(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE NavigateGNSSTest(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ExploreGNSSTest(?e) [1, +INF]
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
        _Emergency(),
        _Explore(entity),
        _ExploreGNSS(entity),
        _Follow(),
        _Freeze(),
        _Help(), 
        _HelpGNSS(),
        _NavigateTo(entity), 
        _NavigateToGNSS(entity),
        _Retreat(), 
        _ReturnToBase(),
        _ReturnToBaseFetch(),
        _Stop()
    ) {

        VALUE Idle() [1, +INF]
        MEETS {
            _Emergency();
            _Explore(?e);
            _ExploreGNSS(?e);
            _Follow();
            _Freeze();
            _Help();
            _HelpGNSS();
            _NavigateTo(?e);
            _NavigateToGNSS(?e);
            _Retreat();
            _ReturnToBase();
            _ReturnToBaseFetch();
            _Stop();
        }

        VALUE _Emergency() [1, 10]
        MEETS {
            Idle();
        }

        VALUE _Explore(?e) [50, 100]
        MEETS {
            Idle();
        }

        VALUE _ExploreGNSS(?e) [50, 100]
        MEETS {
            Idle();
        }

        VALUE _Follow() [50, 100]
        MEETS {
            Idle();
        }

        VALUE _Freeze() [1, 10]
        MEETS {
            Idle();
        }

        VALUE _Help() [50, 100]
        MEETS {
            Idle();
        }

        VALUE _HelpGNSS() [50, 100]
        MEETS {
            Idle();
        }
        
        VALUE _NavigateTo(?e) [50, 100]
        MEETS {
            Idle();
        }

        VALUE _NavigateToGNSS(?e) [50, 100]
        MEETS {
            Idle();
        }

        VALUE _Retreat() [1, 20]
        MEETS {
            Idle();
        }

        VALUE _ReturnToBase() [50, 100]
        MEETS {
            Idle();
        }

        VALUE _ReturnToBaseFetch() [50, 100]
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
        NavigateToGNSS(entity),
        ReturnToBase()
    ) {

        VALUE Idle() [1, +INF]
        MEETS {
            Explore(?e);
            NavigateTo(?e);
            NavigateToGNSS(?e);
            ReturnToBase();
        }

        VALUE Explore(?e) [50, 100]
        MEETS {
            Idle();
        }

        VALUE NavigateTo(?e) [50, 100]
        MEETS {
            Idle();
        }

        VALUE NavigateToGNSS(?e) [50, 100]
        MEETS {
            Idle();
        }

        VALUE ReturnToBase() [50, 100]
        MEETS {
            Idle();
        }
    }


    COMPONENT Test {FLEXIBLE requests(functional)} : TestType;
    COMPONENT Mission {FLEXIBLE goal(functional)} : MissionType;
    COMPONENT UGV {FLEXIBLE tasks(primitive)} : GroundVehicleType;
    COMPONENT UAV {FLEXIBLE commands(primitive)} : AerialVehicleType;


    SYNCHRONIZE Test.requests {

        // navigate request assigned to UGV
        VALUE NavigateTest(?e) {

            d0 <?> UGV.tasks.Idle();                // precondition
            d1 UGV.tasks._NavigateTo(?target);      // effect

            MET-BY d0;
            EQUALS d1;

            ?target = ?e;
        }

        // navigate request assigned to UAV
        VALUE NavigateTest(?e) {

            d0 <?> UAV.commands.Idle();             // precondition
            d1 UAV.tasks.NavigateTo(?target);       // effect

            MET-BY d0;
            EQUALS d1;

            ?target = ?e;
        }

        // navigate request assigned to UGV
        VALUE ExploreTest(?e) {

            d0 <?> UGV.tasks.Idle();                // precondition
            d1 UGV.tasks._Explore(?area);      // effect

            MET-BY d0;
            EQUALS d1;

            ?area = ?e;
        }

        // navigate request assigned to UAV
        VALUE ExploreTest(?e) {

            d0 <?> UAV.commands.Idle();             // precondition
            d1 UAV.tasks.Explore(?area);       // effect

            MET-BY d0;
            EQUALS d1;

            ?area = ?e;
        }


        // target in GNSS coordinates


        // navigate request assigned to UGV
        VALUE NavigateGNSSTest(?e) {

            d0 <?> UGV.tasks.Idle();                // precondition
            d1 UGV.tasks._NavigateToGNSS(?target);      // effect

            MET-BY d0;
            EQUALS d1;

            ?target = ?e;
        }

        // navigate request assigned to UAV
        VALUE NavigateGNSSTest(?e) {

            d0 <?> UAV.commands.Idle();             // precondition
            d1 UAV.tasks.NavigateTo(?target);       // effect

            MET-BY d0;
            EQUALS d1;

            ?target = ?e;
        }

        // navigate request assigned to UGV
        VALUE ExploreGNSSTest(?e) {

            d0 <?> UGV.tasks.Idle();                // precondition
            d1 UGV.tasks._ExploreGNSS(?area);      // effect

            MET-BY d0;
            EQUALS d1;

            ?area = ?e;
        }

        // navigate request assigned to UAV
        VALUE ExploreGNSSTest(?e) {

            d0 <?> UAV.commands.Idle();             // precondition
            d1 UAV.tasks.Explore(?area);       // effect

            MET-BY d0;
            EQUALS d1;

            ?area = ?e;
        }
    }


}
