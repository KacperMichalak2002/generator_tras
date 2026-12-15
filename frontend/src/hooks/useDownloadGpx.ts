import { useMutation } from "@tanstack/react-query";
import { downloadGpx } from "../services/savedRoutesService";
import { downloadBlob } from "../utils/downloadBlob";

function useDownloadGpx() {
  return useMutation({
    mutationFn: downloadGpx,
    onSuccess: ({ blob, fileName }) => downloadBlob(blob, fileName),
  });
}

export default useDownloadGpx;
