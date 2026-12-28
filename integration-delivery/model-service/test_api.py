import unittest, io, base64
from unittest.mock import patch
from fastapi.testclient import TestClient
import main

class Test(unittest.TestCase):
    @patch.object(main,"TOKEN","")
    @patch.object(main,"KEY","test")
    @patch("main.httpx.post")
    @patch.object(main,"MODE","chat")
    def test_api(self,post):
        c=TestClient(main.app)
        assert c.get("/").status_code==404 and c.get("/health").status_code==200 and c.get("/openapi.json").status_code==200
        buf=io.BytesIO()
        main.Image.new("RGB",(64,64)).save(buf,"PNG")
        data=buf.getvalue()
        payload={"image_base64":base64.b64encode(data).decode()}
        resp=post.return_value
        resp.status_code=200
        for cat,spec in main.SCHEMA.items():
            out={"category":cat,"results":[{"path":spec,"confidence":0.8}]}
            resp.json.return_value={"choices":[{"message":{"content":main.json.dumps(out)}}]}
            assert c.post("/predict",json=payload).json()["category"]==cat
            assert c.post("/predict/file",files={"file":("a.png",data)},data={"category":cat}).json()["results"]==out["results"]
        assert c.post("/predict",json={"image_base64":"!"}).status_code==422
        assert c.post("/predict",json={**payload,"category":"茶叶"}).status_code==422
        with patch.object(main,"TOKEN","secret"):
            assert c.post("/predict",json=payload).status_code==401
        with patch.object(main,"KEY",""):
            assert c.post("/predict",json=payload).status_code==503
        with patch.object(main,"MODE","responses"):
            resp.json.return_value={"output":[{"type":"message","content":[{"type":"output_text","text":main.json.dumps(out)}]}]}
            assert c.post("/predict",json=payload).json()["results"]==out["results"]
            assert post.call_args.kwargs["json"]["input"][0]["content"][1]["type"]=="input_image"
        resp.status_code=429
        assert c.post("/predict",json=payload).status_code==502

if __name__=="__main__":
    unittest.main()

