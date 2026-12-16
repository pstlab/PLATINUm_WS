DOMAIN TRIFFID_KNOWLEDGE {

    TEMPORAL_MODULE tm = [0, 10000], 100;

    PAR_TYPE EnumerationParameterType activate = {
        true, false
    };

    PAR_TYPE EnumerationParameterType object = {
        something
    };

    PAR_TYPE EnumerationParameterType help = {
        medical
    };

    PAR_TYPE EnumerationParameterType entity = {
        f1, f10, f100, f101, f102, f103, f104, f105, f106, f107, f108, f109, f11, f110, f111, f112, f113, f114, f115, f116, f117, f118, f119, f12, f120, f121, f122, f123, f124, f125, f126, f127, f128, f129, f13, f130, f131, f132, f133, f134, f135, f136, f137, f138, f139, f14, f140, f141, f142, f143, f144, f145, f146, f147, f148, f149, f15, f150, f151, f152, f153, f154, f155, f156, f157, f158, f159, f16, f160, f161, f162, f163, f164, f165, f166, f167, f168, f169, f17, f170, f171, f172, f173, f174, f175, f176, f177, f178, f179, f18, f180, f181, f182, f183, f184, f185, f186, f188, f19, f2, f20, f21, f22, f23, f24, f25, f26, f27, f28, f29, f3, f30, f31, f32, f33, f34, f35, f36, f37, f38, f39, f4, f40, f41, f42, f43, f44, f45, f46, f47, f48, f49, f5, f51, f52, f53, f54, f55, f56, f57, f58, f59, f6, f60, f61, f62, f63, f64, f65, f66, f67, f68, f69, f7, f70, f71, f72, f73, f74, f75, f76, f77, f78, f79, f8, f80, f81, f82, f83, f84, f85, f86, f87, f88, f89, f9, f90, f91, f92, f93, f94, f95, f96, f97, f98, f99
    };

    COMP_TYPE SingletonStateVariable MissionType(
        Idle(),
        Rescue(entity)
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            Rescue(?e);
        }

        VALUE Rescue(?e) [1, +INF]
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

        VALUE _Help(?e, ?h) [1, 1000]
        MEETS {
            Idle();
        }

        VALUE _NavigateTo(?e) [1, 1000]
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

    COMP_TYPE SingletonStateVariable AgentoperatorType(
        Idle(),
        operatorcapcogass(entity),
        operatorcapgestcomm(entity),
        operatorcaphumandet(entity),
        operatorcapindnav(entity),
        operatorcapmovobj(entity),
        operatorcapoutnav(entity),
        operatorcapphyass(entity),
        operatorcapstruass(entity),
        operatorcaptextcomm(entity),
        operatorcapvocalcomm(entity)
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            operatorcapcogass(?e);
            operatorcapgestcomm(?e);
            operatorcaphumandet(?e);
            operatorcapindnav(?e);
            operatorcapmovobj(?e);
            operatorcapoutnav(?e);
            operatorcapphyass(?e);
            operatorcapstruass(?e);
            operatorcaptextcomm(?e);
            operatorcapvocalcomm(?e);
        }

        VALUE operatorcapcogass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapgestcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcaphumandet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapindnav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapmovobj(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapoutnav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapphyass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapstruass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcaptextcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE operatorcapvocalcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

    }

    COMP_TYPE SingletonStateVariable AgentuavType(
        Idle(),
        uavcapaernav(entity),
        uavcapbuildingdet(entity),
        uavcapfiredet(entity),
        uavcaphumandet(entity)
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            uavcapaernav(?e);
            uavcapbuildingdet(?e);
            uavcapfiredet(?e);
            uavcaphumandet(?e);
        }

        VALUE uavcapaernav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE uavcapbuildingdet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE uavcapfiredet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE uavcaphumandet(?e) [1, +INF]
        MEETS {
            Idle();
        }

    }

    COMP_TYPE SingletonStateVariable AgentugvType(
        Idle(),
        ugvcapcogass(entity),
        ugvcapgasdet(entity),
        ugvcaphumandet(entity),
        ugvcapindoornav(entity),
        ugvcapmovobj(entity),
        ugvcapoutdoornav(entity),
        ugvcapphyass(entity),
        ugvcapsmokedet(entity),
        ugvcaptelcomm(entity),
        ugvcapvocalcomm(entity)
    ) {
        VALUE Idle() [1, +INF]
        MEETS {
            ugvcapcogass(?e);
            ugvcapgasdet(?e);
            ugvcaphumandet(?e);
            ugvcapindoornav(?e);
            ugvcapmovobj(?e);
            ugvcapoutdoornav(?e);
            ugvcapphyass(?e);
            ugvcapsmokedet(?e);
            ugvcaptelcomm(?e);
            ugvcapvocalcomm(?e);
        }

        VALUE ugvcapcogass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapgasdet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcaphumandet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapindoornav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapmovobj(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapoutdoornav(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapphyass(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapsmokedet(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcaptelcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

        VALUE ugvcapvocalcomm(?e) [1, +INF]
        MEETS {
            Idle();
        }

    }

    COMPONENT Mission {FLEXIBLE goal(functional)} : MissionType;
    COMPONENT Agentoperator {FLEXIBLE tasks(primitive)} : AgentoperatorType;
    COMPONENT Agentuav {FLEXIBLE tasks(primitive)} : AgentuavType;
    COMPONENT Agentugv {FLEXIBLE tasks(primitive)} : AgentugvType;
    COMPONENT UGV {FLEXIBLE tasks(primitive)} : GroundVehicleType;

    SYNCHRONIZE Mission.goal {
        VALUE Rescue(?e) {
            d1 Agentugv.tasks.ugvcapphyass(?p1);
            d2 Agentugv.tasks.ugvcapcogass(?p2);

            CONTAINS [0, +INF] [0, +INF] d1;
            CONTAINS [0, +INF] [0, +INF] d2;
            d1 BEFORE [0, +INF] d2;

            ?p1 = ?e;
            ?p2 = ?e;
        }

        VALUE Rescue(?e) {
            d1 Agentoperator.tasks.operatorcapphyass(?p1);
            d2 Agentoperator.tasks.operatorcapcogass(?p2);

            CONTAINS [0, +INF] [0, +INF] d1;
            CONTAINS [0, +INF] [0, +INF] d2;
            d1 BEFORE [0, +INF] d2;

            ?p1 = ?e;
            ?p2 = ?e;
        }

    }

    SYNCHRONIZE Agentugv.tasks {
        VALUE ugvcapcogass(?e) {
            c1 UGV.tasks._NavigateTo(?p1);

            MET-BY c1;

            ?p1 = ?e;
        }

        VALUE ugvcapphyass(?e) {
            c1 UGV.tasks._NavigateTo(?p1);

            MET-BY c1;

            ?p1 = ?e;
        }

    }
}
