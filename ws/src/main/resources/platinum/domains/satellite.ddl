DOMAIN ACTA_SATELLITE
{
	TEMPORAL_MODULE temporal_module = [0, 100], 100;
	
	COMP_TYPE SingletonStateVariable PointingModeType (
		Earth(), Slewing(), Science(), Comm(), Maintenance()
	)
	{
		VALUE Earth() [1, +INF]
		MEETS {
			Slewing();
			Comm();
			Maintenance();
		}
		
		VALUE Slewing() [3, 3]
		MEETS {
			Earth();
			Science();
		}
		
		VALUE Science() [5, 5]
		MEETS {
			Slewing();
		}
		
		VALUE Comm() [10, 25]
		MEETS {
			Earth();
			Maintenance();
		}
		
		VALUE Maintenance() [1, 12]
		MEETS {
			Earth();
		} 
	}
	

	COMP_TYPE SingletonStateVariable GroundStationVisibilityType (Visible(), NotVisible())
	{
		VALUE Visible() [1, +INF]
		MEETS {
			NotVisible();
		}
		
		VALUE NotVisible() [1, +INF]
		MEETS {
			Visible();
		}
	}
	
	COMPONENT PointingMode {FLEXIBLE pm(primitive)} : PointingModeType;
	COMPONENT Window {FLEXIBLE channel(primitive)} : GroundStationVisibilityType;
		
	SYNCHRONIZE PointingMode.pm
	{
		VALUE Science()
		{
			cd0 PointingMode.pm.Comm();
			
			BEFORE [0, +INF] cd0; 
		}
		
		VALUE Comm()
		{
			cd0 <?> Window.channel.Visible();
			
			DURING [0, +INF] [0, +INF] cd0;
		}

	}
}
